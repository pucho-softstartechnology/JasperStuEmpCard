package com.softstar.jaspercard.controller;

import com.softstar.jaspercard.service.CardProblemException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.util.HtmlUtils;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Every failure that leaves this service, said in words: what happened, what to
 * do about it, and a six-character reference that is also in the log beside the
 * stack trace. A browser gets a page; anything else gets the same as JSON.
 */
@RestControllerAdvice
class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String SEND_REFERENCE =
            "Nothing was saved. Send the reference below on: the log has the whole trace under it.";

    /** The failures the service names itself. */
    @ExceptionHandler(CardProblemException.class)
    ResponseEntity<?> problem(CardProblemException e, WebRequest request) {
        return respond(e.status(), request, e, e.getMessage(), e.whatToDo());
    }

    /** An id in the link that will not read as a number. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> wrongType(MethodArgumentTypeMismatchException e, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, request, e,
                "'" + e.getName() + "' in this link is not a number: \"" + e.getValue() + "\".",
                "schoolId, batchId and studentId are all whole numbers. A link built with one of them "
                        + "left empty reads like this.");
    }

    /** The database answered, but it lacks a table or column the service reads. */
    @ExceptionHandler(BadSqlGrammarException.class)
    ResponseEntity<?> wrongDatabase(BadSqlGrammarException e, WebRequest request) {
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, request, e,
                "The database does not have a table or column this service reads: "
                        + message(e.getSQLException()),
                "Check that the service is pointed at the SMG database (DB_URL).");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<?> databaseFailed(DataAccessException e, WebRequest request) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, request, e,
                "The database could not be read: " + message(e),
                "Check that MySQL is up and that DB_URL, DB_USER and DB_PASSWORD still reach it.");
    }

    /** The card could not be made: a design that will not compile or fill, a missing picture. */
    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<?> cannotBuild(IllegalStateException e, WebRequest request) {
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, request, e,
                "This card could not be made: " + message(e),
                "If the line above names a .jrxml or a picture, that file in the templates folder is the "
                        + "one to look at. " + SEND_REFERENCE);
    }

    /** Everything else, including the requests Spring itself turns away, which keep their status. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception e, WebRequest request) {
        if (e instanceof ErrorResponse spring) {
            return respond(HttpStatus.valueOf(spring.getStatusCode().value()), request, e, message(e),
                    "Check the address and that every parameter the link needs is filled in.");
        }
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, request, e,
                "This card stopped on something the service does not expect: " + message(e), SEND_REFERENCE);
    }

    private ResponseEntity<?> respond(HttpStatus status, WebRequest request, Exception e,
                                      String what, String next) {
        String reference = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String where = where(request);
        if (status.is5xxServerError()) {
            log.error("[{}] {} {} -- {}", reference, status.value(), where, what, e);
        } else {
            log.warn("[{}] {} {} -- {}", reference, status.value(), where, what);
        }
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept != null && accept.contains(MediaType.TEXT_HTML_VALUE)) {
            return ResponseEntity.status(status).contentType(MediaType.TEXT_HTML)
                    .body(page(status, what, next, reference, where));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", what);
        body.put("whatToDo", next);
        body.put("reference", reference);
        body.put("status", status.value());
        body.put("request", where);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    /** The request that failed, ids and all. */
    private static String where(WebRequest request) {
        if (request instanceof ServletWebRequest servlet) {
            String query = servlet.getRequest().getQueryString();
            return servlet.getRequest().getMethod() + " " + servlet.getRequest().getRequestURI()
                    + (query == null || query.isBlank() ? "" : "?" + query);
        }
        return request.getDescription(false);
    }

    /** An exception with nothing to say is still named, so the answer is never blank. */
    private static String message(Throwable e) {
        if (e == null) {
            return "(no message)";
        }
        return e.getMessage() == null || e.getMessage().isBlank()
                ? e.getClass().getSimpleName() + " (no message)" : e.getMessage();
    }

    private static String page(HttpStatus status, String what, String next, String reference, String where) {
        return """
                <!doctype html>
                <html lang="en">
                <head><meta charset="utf-8"><title>This card was not created</title></head>
                <body style="font-family: system-ui, sans-serif; margin: 3rem auto; max-width: 42rem;
                             line-height: 1.65; color: #222; padding: 0 1rem;">
                  <h2>This card was not created</h2>
                  <p>%d %s</p>
                  <h3>What happened</h3>
                  <p>%s</p>
                  <h3>What to do</h3>
                  <p>%s</p>
                  <hr>
                  <p>Reference <code>%s</code></p>
                  <p>%s</p>
                </body>
                </html>
                """.formatted(status.value(), status.getReasonPhrase(), HtmlUtils.htmlEscape(what),
                HtmlUtils.htmlEscape(next), reference, HtmlUtils.htmlEscape(where));
    }
}
