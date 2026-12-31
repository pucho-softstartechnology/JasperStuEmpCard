# jasper-id-card

Makes ID cards as PDFs with JasperReports, for printing on CR80 cards
(54 x 85.6 mm, portrait). It runs as its own process next to Liferay/SMG and
only reads the SMG database.

| Card | State |
|---|---|
| Student, one card | works; the columns below still have to be confirmed on real data |
| Student, whole class | not started |
| Employee | not started |

## Running

Java 21 is the only thing needed.

```bash
./gradlew bootJar
cd build/libs
java -jar jasper-id-card-0.0.1.jar
```

The service listens on port 8091. It reads the designs from the `templates`
folder in the directory it is started from; `bootJar` puts a copy beside the jar.
To run from the checkout instead, use `./gradlew bootRun`.

### Settings

Set these in the environment, or in `config/application.yml` beside the jar,
which git ignores.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local `smg74314` | the SMG database; a user with SELECT is enough |
| `CARD_TEMPLATE_DIR` | `templates` | the folder of designs |
| `LIFERAY_BASE_URL` | `http://localhost:8080` | where photos are fetched from |
| `LIFERAY_USERNAME`, `LIFERAY_PASSWORD` or `LIFERAY_AUTH_HEADER` | empty | for photos guests cannot open |
| `IMAGE_CACHE_TTL_MINUTES` | `10` | how long a fetched photo is kept |
| `CARD_API_KEY` | empty | **set in production**: every request except `/preview` must then send it in `X-Api-Key` |
| `CARD_DEMO_ENABLED` | `false` | the lookups and the preview; dev and test boxes only |
| `CARD_LOG_PATH`, `CARD_LOG_MAX_HISTORY_DAYS` | `logs`, `0` | daily files `IdCard-yyMMdd.log`; 0 keeps them all |

Which design a school prints is set in `application.yml`:

```yaml
card:
  student-designs:
    12345: smart-ascension   # schoolId: design code
```

A school that is not listed has to name its design in the link. There is no
default, because a design carries one school's name and address.

## REST API

| Request | Answer |
|---|---|
| `GET /api/student-cards/{studentId}/download?schoolId=..&batchId=..[&design=..]` | the card as a PDF: front, then back |
| `GET /api/student-cards/designs` | the design codes |
| `GET /api/demo/schools`, `/academic-years`, `/batches`, `/students` | ids to try (demo only) |
| `GET /preview`, `GET /preview?design=..[&name=..][&photo=false]` | a design with made-up data, no database needed (demo only) |

A failure says what happened, what to do, and a reference that is also in the
log: as a page for a browser, as JSON for anything else.

`postman/` holds a collection with Local and QA environments. Import all three,
pick an environment, and work down the folders.

## Where the student card's fields come from

| On the card | Column |
|---|---|
| Name | `fsdata_student.englishName`, or `fullName` when that is empty |
| Student ID | `fsdata_student.registrationId` |
| Grade | `fsdata_courses.courseName` |
| Academic Year | `fsdata_academicyear.academicYearName` of the class |
| Photo | the latest `fsdatamodule_fsdocuments` row with `personType = 1` and `docPurpose = 'profilePicture'`, through `dlfileentry` |
| QR code | `fsdata_student.uuid_` (to be confirmed) |

The student has to be enrolled in the class and the school of the link.

## Designs

A student design is two files in `templates/`:

```
student-<code>-front.jrxml
student-<code>-back.jrxml
```

with their pictures in `templates/images/`. Adding the two files adds the design;
no Java change is needed. An edited file is compiled again for the next card,
without a restart. If it does not compile, the last version that did keeps
printing and the log says why.

The service fills these parameters:

| Parameter | Type | Side |
|---|---|---|
| `imagesDir` | String | both: the full path of `templates/images` |
| `studentName`, `registrationId`, `gradeName`, `academicYear` | String | front |
| `photo` | InputStream | front: cropped to 95:83, never stretched; null when there is none |
| `qrCode` | InputStream | back |

`./gradlew exportTemplates -PtemplatesDir=/path/on/server` copies the designs and
pictures to a folder of your choice.

## Tests

```bash
./gradlew test
```

The tests need no database or Liferay, and they print every student design in
`templates/`.
