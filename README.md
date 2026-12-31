# jasper-id-card

Makes student and employee ID cards as PDFs with JasperReports. It runs as its
own process next to Liferay/SMG and only reads the SMG database.

| Card | Size, portrait | State |
|---|---|---|
| Student, one card | CR80, 54 x 85.6 mm | works; some columns to be confirmed |
| Employee, one card | 2 x 3 in, 50.8 x 76.2 mm | works; some columns to be confirmed |
| Whole class, whole department | | not started |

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
  employee-designs:
    12345: softstar
```

A school that is not listed has to name its design in the link. There is no
default, because a design carries one organisation's name and address.

## REST API

| Request | Answer |
|---|---|
| `GET /api/student-cards/{studentId}/download?schoolId=..&batchId=..[&design=..]` | the card as a PDF: front, then back |
| `GET /api/employee-cards/{employeeId}/download?schoolId=..[&design=..]` | the same for an employee |
| `GET /api/student-cards/designs`, `GET /api/employee-cards/designs` | the design codes |
| `GET /api/demo/schools`, `/academic-years`, `/batches`, `/students`, `/employees` | ids to try (demo only) |
| `GET /preview` | the designs, as links (demo only) |
| `GET /preview?design=..[&name=..][&photo=false]` | a student design with made-up data, no database needed (demo only) |
| `GET /preview?type=employee&design=..[&name=..][&position=..][&photo=false]` | the same for an employee design (demo only) |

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

## Where the employee card's fields come from

| On the card | Column |
|---|---|
| ID | `fsdata_employee.registrationId` (to be confirmed) |
| Name | `user_.firstName`, `middleName`, `lastName` of the employee's `loginUserId` |
| NRC | `fsdata_employee.nrcnumber` (to be confirmed), printed as it is stored |
| Position | `user_.jobTitle` |
| Email | `user_.emailAddress` |
| Photo | the latest `fsdatamodule_employeedocument` row whose `docType` is Photo, Profile, Profile Photo or Profile Picture (to be confirmed), through `dlfileentry` |

The employee has to be active (`employeeStatus = 'A'`) and a member of the
school's Liferay site. A column the database does not have is named in the error.

## Designs

A design is two files in `templates/`:

```
student-<code>-front.jrxml     employee-<code>-front.jrxml
student-<code>-back.jrxml      employee-<code>-back.jrxml
```

with their pictures in `templates/images/`. Adding the two files adds the design;
no Java change is needed. An edited file is compiled again for the next card,
without a restart. If it does not compile, the last version that did keeps
printing and the log says why.

The service fills these parameters:

| Parameter | Type | Given to |
|---|---|---|
| `imagesDir` | String | every side: the full path of `templates/images` |
| `photo` | InputStream | both fronts: cropped to 95:83 for a student and 3:4 for an employee, never stretched; null when there is none |
| `studentName`, `registrationId`, `gradeName`, `academicYear` | String | student front |
| `qrCode` | InputStream | student back |
| `employeeName`, `employeeCode`, `nrc`, `position`, `email` | String | employee front |

`./gradlew exportTemplates -PtemplatesDir=/path/on/server` copies the designs and
pictures to a folder of your choice.

## Tests

```bash
./gradlew test
```

The tests need no database or Liferay, and they print every design in
`templates/`.
