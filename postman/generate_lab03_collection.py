"""Generate the Volunteer Shift Hub Lab 03 Postman collection."""

import json
from pathlib import Path

OUTPUT = Path(__file__).resolve().parent / (
    "VolunteerShiftHub_Lab03.postman_collection.json"
)

COLLECTION = {
    "info": {
        "name": "Volunteer Shift Hub | Lab 03 | Complete API Tests",
        "description": (
            "Lab 03 validation, pagination, filtering, exception "
            "handling and database integrity tests. "
            "Run only against an isolated, empty testing database. "
            "Execute the entire collection in order."
        ),
        "schema": (
            "https://schema.getpostman.com/json/"
            "collection/v2.1.0/collection.json"
        ),
    },
    "variable": [
        {"key": "baseUrl", "value": "http://127.0.0.1:8080"},
        {"key": "runToken", "value": ""},
        {"key": "emailA", "value": ""},
        {"key": "emailB", "value": ""},
        {"key": "emailC", "value": ""},
        {"key": "tag", "value": ""},
        {"key": "tagUpper", "value": ""},
        {"key": "missingTag", "value": ""},
        {"key": "ownerA", "value": ""},
        {"key": "ownerB", "value": ""},
        {"key": "ownerC", "value": ""},
        {"key": "shiftA", "value": ""},
        {"key": "shiftB", "value": ""},
        {"key": "shiftC", "value": ""},
        {"key": "missingId", "value": "9007199254740991"},
        {"key": "ready", "value": "false"},
    ],
    "item": [],
}


def script_event(kind, source):
    return {
        "listen": kind,
        "script": {
            "type": "text/javascript",
            "exec": source.strip().splitlines(),
        },
    }


def folder(name, description=""):
    result = {
        "name": name,
        "description": description,
        "item": [],
    }
    COLLECTION["item"].append(result)
    return result


def request(
    group,
    name,
    method,
    path,
    status=200,
    body=None,
    raw_body=None,
    tests="",
    prerequest="",
    content_type="application/json",
):
    headers = [
        {"key": "Accept", "value": "application/json"}
    ]

    definition = {
        "method": method,
        "header": headers,
        "url": "{{baseUrl}}" + path,
    }

    if body is not None or raw_body is not None:
        headers.append({
            "key": "Content-Type",
            "value": content_type,
        })

        definition["body"] = {
            "mode": "raw",
            "raw": (
                raw_body if raw_body is not None
                else json.dumps(body, indent=2)
            ),
            "options": {
                "raw": {"language": "json"}
            },
        }

    test_source = f'''
pm.test("HTTP {status}", function () {{
    pm.response.to.have.status({status});
}});
''' + tests

    item = {
        "name": name,
        "request": definition,
        "event": [
            script_event("test", test_source)
        ],
    }

    if prerequest:
        item["event"].insert(
            0, script_event("prerequest", prerequest)
        )

    group["item"].append(item)
    return item


def error_tests(status):
    return f'''
pm.test("Standardized ErrorResponse", function () {{
    const result = pm.response.json();

    pm.expect(result).to.have.all.keys(
        "status", "message", "path", "errors"
    );

    pm.expect(result.status).to.eql({status});
    pm.expect(result.message).to.be.a("string");
    pm.expect(result.message.trim().length).to.be.above(0);

    const url = pm.variables.replaceIn(
        pm.request.url.toString()
    );

    const expectedPath = url
        .replace(/^https?:\\/\\/[^/]+/, "")
        .split("?")[0];

    pm.expect(result.path).to.eql(expectedPath);
    pm.expect(result.errors).to.be.an("object");
}});
'''


def page_tests(page, size, total, expected_ids):
    total_pages = (total + size - 1) // size
    first = total == 0 or page == 0
    last = total == 0 or page + 1 >= total_pages

    return f'''
pm.test("Complete pagination contract", function () {{
    const result = pm.response.json();

    pm.expect(result).to.have.all.keys(
        "content", "page", "size", "totalElements",
        "totalPages", "first", "last"
    );

    pm.expect(result.content).to.be.an("array");
    pm.expect(result.page).to.eql({page});
    pm.expect(result.size).to.eql({size});
    pm.expect(result.totalElements).to.eql({total});
    pm.expect(result.totalPages).to.eql({total_pages});
    pm.expect(result.first).to.eql({json.dumps(first)});
    pm.expect(result.last).to.eql({json.dumps(last)});
}});

pm.test("Correct records in ascending ID order", function () {{
    const result = pm.response.json();
    const expectedIds = {expected_ids};

    pm.expect(result.content.map(x => x.id))
        .to.eql(expectedIds);
}});
'''


def build_baseline():
    group = folder(
        "01 - Baseline and safety checks",
        "Verify an empty isolated database before creating fixtures.",
    )

    initialize = '''
const cv = pm.collectionVariables;

cv.set("ready", "false");

[
    "ownerA", "ownerB", "ownerC",
    "shiftA", "shiftB", "shiftC"
].forEach(key => cv.set(key, ""));

const token = Date.now().toString(36)
    + "-" + Math.random().toString(36).slice(2, 10);

cv.set("runToken", token);
cv.set("emailA", "lab03-a-" + token + "@example.test");
cv.set("emailB", "lab03-b-" + token + "@example.test");
cv.set("emailC", "lab03-c-" + token + "@example.test");
cv.set("tag", "cleanup-" + token);
cv.set("tagUpper", cv.get("tag").toUpperCase());
cv.set("missingTag", "no-match-" + token);
'''

    empty_guard = '''
const response = pm.response.json();

if (
    pm.response.code !== 200 ||
    !Array.isArray(response.content) ||
    response.content.length !== 0 ||
    response.totalElements !== 0
) {
    pm.collectionVariables.set("ready", "false");

    pm.test("Safety: database must be empty", function () {
        pm.expect.fail(
            "Use an empty isolated testing database."
        );
    });

    pm.execution.setNextRequest(null);
}
'''

    request(
        group,
        "01 GET profiles - empty baseline",
        "GET",
        "/api/profiles",
        tests=page_tests(0, 10, 0, "[]") + empty_guard,
        prerequest=initialize,
    )

    request(
        group,
        "02 GET listings - empty baseline",
        "GET",
        "/api/listings",
        tests=page_tests(0, 10, 0, "[]") + empty_guard,
    )

    request(
        group,
        "03 GET profiles - empty tag search",
        "GET",
        "/api/profiles/search?tag={{missingTag}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    request(
        group,
        "04 GET listings - empty tag search",
        "GET",
        "/api/listings/search?tag={{missingTag}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    request(
        group,
        "05 GET listings - nonexistent owner",
        "GET",
        "/api/listings/by-owner/{{missingId}}",
        status=404,
        tests=error_tests(404) + '''
if (pm.response.code === 404) {
    pm.collectionVariables.set("ready", "true");
}
''',
    )



def organizer_tests(
    id_key,
    name,
    email_key,
    mission,
    causes,
    capture=False,
):
    return f"""
const result = pm.response.json();
const cv = pm.collectionVariables;

pm.test("Organizer response structure", function () {{
    pm.expect(result).to.have.all.keys(
        "id", "organizationName", "email",
        "mission", "causes"
    );

    pm.expect(Number.isSafeInteger(result.id))
        .to.eql(true);
    pm.expect(result.id).to.be.above(0);
}});

pm.test("Organizer fields match expected values", function () {{
    pm.expect(result.organizationName)
        .to.eql({json.dumps(name)});

    pm.expect(result.email)
        .to.eql(cv.get("{email_key}"));

    pm.expect(result.mission)
        .to.eql({json.dumps(mission)});

    const expectedCauses = {causes};

    pm.expect(result.causes).to.be.an("array");
    pm.expect([...result.causes].sort())
        .to.eql([...expectedCauses].sort());
}});
""" + (
        f"""
const previousIds = ["ownerA", "ownerB", "ownerC"]
    .filter(key => key !== "{id_key}")
    .map(key => Number(cv.get(key)))
    .filter(id => id > 0);

const validId =
    Number.isSafeInteger(result.id) &&
    result.id > 0 &&
    !previousIds.includes(result.id);

pm.test("New organizer has a unique generated ID", function () {{
    pm.expect(validId).to.eql(true);
}});

if (
    pm.response.code === 201 &&
    validId &&
    result.email === cv.get("{email_key}")
) {{
    cv.set("{id_key}", String(result.id));
}} else {{
    cv.set("ready", "false");
    pm.execution.setNextRequest(null);
}}
"""
        if capture else
        f"""
pm.test("Organizer ID is preserved", function () {{
    pm.expect(result.id)
        .to.eql(Number(cv.get("{id_key}")));
}});
"""
    )


def build_organizers():
    group = folder(
        "02 - Organizer Profile",
        "Valid organizer operations and fixture preparation.",
    )

    group["event"] = [
        script_event("prerequest", """
const cv = pm.collectionVariables;

if (cv.get("ready") !== "true") {
    throw new Error(
        "Safety guard: execute baseline checks first."
    );
}

const url = pm.variables.replaceIn(
    pm.request.url.toString()
);

if (!url.startsWith("http://127.0.0.1:8080/")) {
    throw new Error(
        "Safety guard: only the local testing server is allowed."
    );
}

["ownerA", "ownerB", "ownerC"].forEach(key => {
    if (pm.request.url.toString().includes("{{" + key + "}}")) {
        const id = Number(cv.get(key));

        if (!Number.isSafeInteger(id) || id <= 0) {
            throw new Error(
                "Missing or invalid fixture ID: " + key
            );
        }
    }
});
""")
    ]

    name_a = "River Cleanup Collective"
    mission_a = "Organizes riverside cleanups"

    name_b = "Community Volunteer Network"
    mission_b = "Coordinates community volunteers"

    name_c = "Neighborhood Support Group"
    mission_c = "Supports neighborhood improvement"

    tags_a = '["cleanup", cv.get("tag")]'
    tags_b = '["community", cv.get("tag")]'
    tags_c = '["education"]'

    request(
        group,
        "01 POST create organizer A",
        "POST",
        "/api/profiles",
        status=201,
        body={
            "organizationName": "  " + name_a + "  ",
            "email": "  {{emailA}}  ",
            "mission": "  " + mission_a + "  ",
            "causes": ["  cleanup  ", " {{tag}} "],
        },
        tests=organizer_tests(
            "ownerA", name_a, "emailA",
            mission_a, tags_a, capture=True,
        ),
    )

    request(
        group,
        "02 POST create organizer B",
        "POST",
        "/api/profiles",
        status=201,
        body={
            "organizationName": name_b,
            "email": "{{emailB}}",
            "mission": mission_b,
            "causes": ["community", "{{tag}}"],
        },
        tests=organizer_tests(
            "ownerB", name_b, "emailB",
            mission_b, tags_b, capture=True,
        ),
    )

    request(
        group,
        "03 POST create organizer C",
        "POST",
        "/api/profiles",
        status=201,
        body={
            "organizationName": name_c,
            "email": "{{emailC}}",
            "mission": mission_c,
            "causes": ["education"],
        },
        tests=organizer_tests(
            "ownerC", name_c, "emailC",
            mission_c, tags_c, capture=True,
        ),
    )

    request(
        group,
        "04 GET organizer A",
        "GET",
        "/api/profiles/{{ownerA}}",
        tests=organizer_tests(
            "ownerA", name_a, "emailA",
            mission_a, tags_a,
        ),
    )

    all_ids = """
["ownerA", "ownerB", "ownerC"]
    .map(key => Number(pm.collectionVariables.get(key)))
    .sort((a, b) => a - b)
"""

    matching_ids = """
["ownerA", "ownerB"]
    .map(key => Number(pm.collectionVariables.get(key)))
    .sort((a, b) => a - b)
"""

    request(
        group,
        "05 GET all organizers",
        "GET",
        "/api/profiles",
        tests=page_tests(0, 10, 3, all_ids),
    )

    request(
        group,
        "06 GET exact tag search",
        "GET",
        "/api/profiles/search?tag={{tag}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "07 GET uppercase tag search",
        "GET",
        "/api/profiles/search?tag={{tagUpper}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "08 GET partial tag does not match",
        "GET",
        "/api/profiles/search?tag={{runToken}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    request(
        group,
        "09 GET unknown tag",
        "GET",
        "/api/profiles/search?tag={{missingTag}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    replaced_name = "River Cleanup Collective Updated"
    replaced_mission = "Coordinates weekly environmental projects"
    patched_mission = "Coordinates weekend environmental projects"

    request(
        group,
        "10 PUT replace organizer A",
        "PUT",
        "/api/profiles/{{ownerA}}",
        body={
            "organizationName": replaced_name,
            "email": "{{emailAUpper}}",
            "mission": replaced_mission,
            "causes": ["environment", "{{tag}}"],
        },
        prerequest="""
const cv = pm.collectionVariables;
pm.variables.set(
    "emailAUpper",
    cv.get("emailA").toUpperCase()
);
""",
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            replaced_mission,
            '["environment", cv.get("tag")]',
        ),
    )

    request(
        group,
        "11 PATCH organizer mission",
        "PATCH",
        "/api/profiles/{{ownerA}}",
        body={
            "mission": "  " + patched_mission + "  ",
        },
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            patched_mission,
            '["environment", cv.get("tag")]',
        ),
    )

    request(
        group,
        "12 PATCH empty object preserves fields",
        "PATCH",
        "/api/profiles/{{ownerA}}",
        body={},
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            patched_mission,
            '["environment", cv.get("tag")]',
        ),
    )

    request(
        group,
        "13 PATCH clear organizer causes",
        "PATCH",
        "/api/profiles/{{ownerA}}",
        body={"causes": []},
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            patched_mission, "[]",
        ),
    )

    request(
        group,
        "14 GET search after clearing causes",
        "GET",
        "/api/profiles/search?tag={{tag}}",
        tests=page_tests(
            0, 10, 1,
            '[Number(pm.collectionVariables.get("ownerB"))]',
        ),
    )

    request(
        group,
        "15 PATCH restore organizer causes",
        "PATCH",
        "/api/profiles/{{ownerA}}",
        body={"causes": ["cleanup", "{{tag}}"]},
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            patched_mission, tags_a,
        ),
    )

    request(
        group,
        "16 GET restored tag search",
        "GET",
        "/api/profiles/search?tag={{tag}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "17 GET verify final organizer A",
        "GET",
        "/api/profiles/{{ownerA}}",
        tests=organizer_tests(
            "ownerA", replaced_name, "emailA",
            patched_mission, tags_a,
        ),
    )

    request(
        group,
        "18 GET verify organizer B unchanged",
        "GET",
        "/api/profiles/{{ownerB}}",
        tests=organizer_tests(
            "ownerB", name_b, "emailB",
            mission_b, tags_b,
        ),
    )

    request(
        group,
        "19 GET verify organizer C unchanged",
        "GET",
        "/api/profiles/{{ownerC}}",
        tests=organizer_tests(
            "ownerC", name_c, "emailC",
            mission_c, tags_c,
        ),
    )

    request(
        group,
        "20 GET verify exactly three organizers",
        "GET",
        "/api/profiles",
        tests=page_tests(0, 10, 3, all_ids),
    )



def fixture_ids(*keys):
    return (
        json.dumps(list(keys))
        + '.map(key => Number(pm.collectionVariables.get(key)))'
        + '.sort((a, b) => a - b)'
    )


def shift_tests(
    id_key,
    title,
    description,
    tags,
    owner_key,
    capture=False,
):
    return f"""
const result = pm.response.json();
const cv = pm.collectionVariables;

pm.test("Volunteer shift response structure", function () {{
    pm.expect(result).to.have.all.keys(
        "id", "title", "description",
        "causeTags", "ownerId"
    );

    pm.expect(Number.isSafeInteger(result.id))
        .to.eql(true);

    pm.expect(result.id).to.be.above(0);
}});

pm.test("Volunteer shift fields match expected values", function () {{
    pm.expect(result.title)
        .to.eql({json.dumps(title)});

    pm.expect(result.description)
        .to.eql({json.dumps(description)});

    pm.expect(result.ownerId)
        .to.eql(Number(cv.get("{owner_key}")));

    const expectedTags = {tags};

    pm.expect(result.causeTags).to.be.an("array");

    pm.expect([...result.causeTags].sort())
        .to.eql([...expectedTags].sort());
}});
""" + (
        f"""
const previousIds = ["shiftA", "shiftB", "shiftC"]
    .filter(key => key !== "{id_key}")
    .map(key => Number(cv.get(key)))
    .filter(id => id > 0);

const validId =
    Number.isSafeInteger(result.id) &&
    result.id > 0 &&
    !previousIds.includes(result.id);

pm.test("New shift has a unique generated ID", function () {{
    pm.expect(validId).to.eql(true);
}});

if (
    pm.response.code === 201 &&
    validId &&
    result.ownerId === Number(cv.get("{owner_key}"))
) {{
    cv.set("{id_key}", String(result.id));
}} else {{
    cv.set("ready", "false");
    pm.execution.setNextRequest(null);
}}
"""
        if capture else
        f"""
pm.test("Volunteer shift ID is preserved", function () {{
    pm.expect(result.id)
        .to.eql(Number(cv.get("{id_key}")));
}});
"""
    )


def shift_body(title, description, tags, owner_key):
    payload = {
        "title": title,
        "description": description,
        "causeTags": tags,
        "ownerId": "__OWNER_ID__",
    }

    return json.dumps(payload, indent=2).replace(
        '"__OWNER_ID__"',
        "{{" + owner_key + "}}",
    )


def build_shifts():
    group = folder(
        "03 - Volunteer Shift",
        "Valid listing operations and owner relationships.",
    )

    group["event"] = [
        script_event("prerequest", """
const cv = pm.collectionVariables;

const url = pm.variables.replaceIn(
    pm.request.url.toString()
);

const validOwners = [
    "ownerA", "ownerB", "ownerC"
].every(key => {
    const id = Number(cv.get(key));
    return Number.isSafeInteger(id) && id > 0;
});

if (
    cv.get("ready") !== "true" ||
    !validOwners ||
    !url.startsWith("http://127.0.0.1:8080/")
) {
    pm.execution.skipRequest();
    throw new Error(
        "Safety guard: run the complete collection in order."
    );
}

["shiftA", "shiftB", "shiftC"].forEach(key => {
    if (pm.request.url.toString().includes("{{" + key + "}}")) {
        const id = Number(cv.get(key));

        if (!Number.isSafeInteger(id) || id <= 0) {
            pm.execution.skipRequest();
            throw new Error("Invalid fixture ID: " + key);
        }
    }
});
""")
    ]

    title_a = "Riverside sorting shift"
    description_a = "Saturday 09:00 at the east entrance"

    title_b = "Park cleanup shift"
    description_b = "Sunday 08:00 at the park entrance"

    title_c = "Community tutoring shift"
    description_c = "Monday 10:00 at the community center"

    tags_a = '["cleanup", cv.get("tag")]'
    tags_b = '["cleanup", cv.get("tag")]'
    tags_c = '["education"]'

    request(
        group,
        "01 POST create shift A",
        "POST",
        "/api/listings",
        status=201,
        raw_body=shift_body(
            "  " + title_a + "  ",
            "  " + description_a + "  ",
            ["  CLEANUP  ", " {{tagUpper}} "],
            "ownerA",
        ),
        tests=shift_tests(
            "shiftA", title_a, description_a,
            tags_a, "ownerA", capture=True,
        ),
    )

    request(
        group,
        "02 POST create shift B",
        "POST",
        "/api/listings",
        status=201,
        raw_body=shift_body(
            title_b, description_b,
            ["cleanup", "{{tag}}"],
            "ownerA",
        ),
        tests=shift_tests(
            "shiftB", title_b, description_b,
            tags_b, "ownerA", capture=True,
        ),
    )

    request(
        group,
        "03 POST create shift C",
        "POST",
        "/api/listings",
        status=201,
        raw_body=shift_body(
            title_c, description_c,
            ["education"], "ownerB",
        ),
        tests=shift_tests(
            "shiftC", title_c, description_c,
            tags_c, "ownerB", capture=True,
        ),
    )

    request(
        group,
        "04 GET shift A",
        "GET",
        "/api/listings/{{shiftA}}",
        tests=shift_tests(
            "shiftA", title_a, description_a,
            tags_a, "ownerA",
        ),
    )

    all_ids = fixture_ids(
        "shiftA", "shiftB", "shiftC"
    )

    matching_ids = fixture_ids(
        "shiftA", "shiftB"
    )

    request(
        group,
        "05 GET all volunteer shifts",
        "GET",
        "/api/listings",
        tests=page_tests(0, 10, 3, all_ids),
    )

    request(
        group,
        "06 GET exact tag search",
        "GET",
        "/api/listings/search?tag={{tag}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "07 GET uppercase tag search",
        "GET",
        "/api/listings/search?tag={{tagUpper}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "08 GET partial tag does not match",
        "GET",
        "/api/listings/search?tag={{runToken}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    request(
        group,
        "09 GET unknown tag",
        "GET",
        "/api/listings/search?tag={{missingTag}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    request(
        group,
        "10 GET shifts owned by organizer A",
        "GET",
        "/api/listings/by-owner/{{ownerA}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "11 GET shifts owned by organizer B",
        "GET",
        "/api/listings/by-owner/{{ownerB}}",
        tests=page_tests(
            0, 10, 1, fixture_ids("shiftC")
        ),
    )

    request(
        group,
        "12 GET existing organizer without shifts",
        "GET",
        "/api/listings/by-owner/{{ownerC}}",
        tests=page_tests(0, 10, 0, "[]"),
    )

    replaced_title = "Riverside sorting shift Updated"

    replaced_description = (
        "Sunday 10:00 at the west entrance"
    )

    patched_description = (
        "Sunday 11:00 at the west entrance"
    )

    replaced_tags = '["community", cv.get("tag")]'

    request(
        group,
        "13 PUT replace shift A and change owner",
        "PUT",
        "/api/listings/{{shiftA}}",
        raw_body=shift_body(
            replaced_title,
            replaced_description,
            ["community", "{{tag}}"],
            "ownerB",
        ),
        tests=shift_tests(
            "shiftA", replaced_title,
            replaced_description,
            replaced_tags, "ownerB",
        ),
    )

    request(
        group,
        "14 GET old owner after reassignment",
        "GET",
        "/api/listings/by-owner/{{ownerA}}",
        tests=page_tests(
            0, 10, 1, fixture_ids("shiftB")
        ),
    )

    request(
        group,
        "15 GET new owner after reassignment",
        "GET",
        "/api/listings/by-owner/{{ownerB}}",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("shiftA", "shiftC"),
        ),
    )

    request(
        group,
        "16 PATCH shift description",
        "PATCH",
        "/api/listings/{{shiftA}}",
        body={
            "description": "  "
            + patched_description + "  "
        },
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            replaced_tags, "ownerB",
        ),
    )

    request(
        group,
        "17 PATCH owner back to organizer A",
        "PATCH",
        "/api/listings/{{shiftA}}",
        raw_body='{"ownerId": {{ownerA}}}',
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            replaced_tags, "ownerA",
        ),
    )

    request(
        group,
        "18 PATCH empty object preserves fields",
        "PATCH",
        "/api/listings/{{shiftA}}",
        body={},
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            replaced_tags, "ownerA",
        ),
    )

    request(
        group,
        "19 PATCH clear cause tags",
        "PATCH",
        "/api/listings/{{shiftA}}",
        body={"causeTags": []},
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            "[]", "ownerA",
        ),
    )

    request(
        group,
        "20 GET search after clearing tags",
        "GET",
        "/api/listings/search?tag={{tag}}",
        tests=page_tests(
            0, 10, 1, fixture_ids("shiftB")
        ),
    )

    request(
        group,
        "21 PATCH restore cause tags",
        "PATCH",
        "/api/listings/{{shiftA}}",
        body={"causeTags": ["cleanup", "{{tag}}"]},
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            tags_a, "ownerA",
        ),
    )

    request(
        group,
        "22 GET restored tag search",
        "GET",
        "/api/listings/search?tag={{tag}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "23 GET verify final shift A",
        "GET",
        "/api/listings/{{shiftA}}",
        tests=shift_tests(
            "shiftA", replaced_title,
            patched_description,
            tags_a, "ownerA",
        ),
    )

    request(
        group,
        "24 GET verify shift B unchanged",
        "GET",
        "/api/listings/{{shiftB}}",
        tests=shift_tests(
            "shiftB", title_b, description_b,
            tags_b, "ownerA",
        ),
    )

    request(
        group,
        "25 GET verify shift C unchanged",
        "GET",
        "/api/listings/{{shiftC}}",
        tests=shift_tests(
            "shiftC", title_c, description_c,
            tags_c, "ownerB",
        ),
    )

    request(
        group,
        "26 GET verify exactly three shifts",
        "GET",
        "/api/listings",
        tests=page_tests(0, 10, 3, all_ids),
    )

    request(
        group,
        "27 GET verify final owner A relationships",
        "GET",
        "/api/listings/by-owner/{{ownerA}}",
        tests=page_tests(0, 10, 2, matching_ids),
    )

    request(
        group,
        "28 GET verify final owner B relationships",
        "GET",
        "/api/listings/by-owner/{{ownerB}}",
        tests=page_tests(
            0, 10, 1, fixture_ids("shiftC")
        ),
    )



def build_pagination():
    group = folder(
        "04 - Pagination and Filtering",
        "Page boundaries, metadata, ordering and filtered totals.",
    )

    group["event"] = [
        script_event("prerequest", """
const cv = pm.collectionVariables;

const validFixtures = [
    "ownerA", "ownerB", "ownerC",
    "shiftA", "shiftB", "shiftC"
].every(key => {
    const id = Number(cv.get(key));
    return Number.isSafeInteger(id) && id > 0;
});

const url = pm.variables.replaceIn(
    pm.request.url.toString()
);

if (
    cv.get("ready") !== "true" ||
    !validFixtures ||
    !url.startsWith("http://127.0.0.1:8080/")
) {
    pm.execution.skipRequest();
    throw new Error(
        "Safety guard: required fixtures are unavailable."
    );
}
""")
    ]

    endpoints = [
        (
            "Organizer collection",
            "/api/profiles",
            ("ownerA", "ownerB", "ownerC"),
        ),
        (
            "Organizer tag search",
            "/api/profiles/search?tag={{tagUpper}}",
            ("ownerA", "ownerB"),
        ),
        (
            "Volunteer shift collection",
            "/api/listings",
            ("shiftA", "shiftB", "shiftC"),
        ),
        (
            "Volunteer shift tag search",
            "/api/listings/search?tag={{tagUpper}}",
            ("shiftA", "shiftB"),
        ),
        (
            "Owner-filtered volunteer shifts",
            "/api/listings/by-owner/{{ownerA}}",
            ("shiftA", "shiftB"),
        ),
    ]

    counter = 0

    def add_page(label, endpoint, keys, page, size):
        nonlocal counter

        counter += 1

        separator = "&" if "?" in endpoint else "?"

        url = (
            endpoint
            + separator
            + f"page={page}&size={size}"
        )

        start = page * size
        end = start + size

        expected_ids = (
            fixture_ids(*keys)
            + f".slice({start}, {end})"
        )

        request(
            group,
            f"{counter:02d} GET {label} "
            f"page={page} size={size}",
            "GET",
            url,
            tests=page_tests(
                page,
                size,
                len(keys),
                expected_ids,
            ),
        )

    for label, endpoint, keys in endpoints:

        # First and second pages.
        add_page(label, endpoint, keys, 0, 1)
        add_page(label, endpoint, keys, 1, 1)

        # Last page with one record per page.
        add_page(
            label, endpoint, keys,
            len(keys) - 1, 1,
        )

        # Page size greater than one.
        add_page(label, endpoint, keys, 0, 2)
        add_page(label, endpoint, keys, 1, 2)

        # Maximum permitted page size.
        add_page(label, endpoint, keys, 0, 100)

        # Out-of-range page.
        add_page(label, endpoint, keys, 10, 2)

        # Largest supported Java integer page.
        add_page(
            label, endpoint, keys,
            2147483647, 100,
        )

    empty_endpoints = [
        (
            "Empty organizer search",
            "/api/profiles/search?tag={{missingTag}}",
        ),
        (
            "Empty volunteer shift search",
            "/api/listings/search?tag={{missingTag}}",
        ),
        (
            "Existing organizer without shifts",
            "/api/listings/by-owner/{{ownerC}}",
        ),
    ]

    for label, endpoint in empty_endpoints:
        add_page(label, endpoint, (), 0, 1)
        add_page(label, endpoint, (), 5, 2)
        add_page(
            label, endpoint, (),
            2147483647, 100,
        )

    # Verify trimming of search query parameters.
    counter += 1

    request(
        group,
        f"{counter:02d} GET organizer search with padded tag",
        "GET",
        "/api/profiles/search?tag=%20{{tagUpper}}%20",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("ownerA", "ownerB"),
        ),
    )

    counter += 1

    request(
        group,
        f"{counter:02d} GET shift search with padded tag",
        "GET",
        "/api/listings/search?tag=%20{{tagUpper}}%20",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("shiftA", "shiftB"),
        ),
    )



def validation_guard(group):
    group["event"] = [
        script_event("prerequest", """
const cv = pm.collectionVariables;

const validFixtures = [
    "ownerA", "ownerB", "ownerC",
    "shiftA", "shiftB", "shiftC"
].every(key => {
    const id = Number(cv.get(key));
    return Number.isSafeInteger(id) && id > 0;
});

const url = pm.variables.replaceIn(
    pm.request.url.toString()
);

if (
    cv.get("ready") !== "true" ||
    !validFixtures ||
    !url.startsWith("http://127.0.0.1:8080/")
) {
    pm.execution.skipRequest();
    throw new Error(
        "Safety guard: required fixtures are unavailable."
    );
}
""")
    ]


def validation_error_tests(status, field=None):
    tests = error_tests(status)

    if field is not None:
        tests += """
pm.test("Expected validation field is present", function () {
    const data = pm.response.json();
    pm.expect(
        Object.keys(data.errors).some(
            key => key === %s ||
                   key.startsWith(%s + "[") ||
                   key.startsWith(%s + ".")
        )
    ).to.equal(true);
});
""" % (
            json.dumps(field),
            json.dumps(field),
            json.dumps(field),
        )

    return tests


def build_organizer_validation():
    group = folder(
        "05 - Organizer Validation",
        "Invalid organizer requests and standardized errors.",
    )

    validation_guard(group)

    valid = {
        "organizationName": "Validation Test Organizer",
        "email": "validation-{{runToken}}@example.test",
        "mission": "Organizes community volunteer activities",
        "causes": ["cleanup"],
    }

    counter = 0

    def reject(label, method, endpoint, body=None,
               status=400, field=None, raw_body=None):

        nonlocal counter
        counter += 1

        request(
            group,
            f"{counter:02d} {method} {label}",
            method,
            endpoint,
            status=status,
            body=body,
            raw_body=raw_body,
            tests=validation_error_tests(status, field),
        )

    invalid_fields = [
        ("blank organization name",
         "organizationName", "   "),

        ("organization name too short",
         "organizationName", "A"),

        ("organization name too long",
         "organizationName", "A" * 101),

        ("blank email",
         "email", "   "),

        ("invalid email",
         "email", "not-an-email"),

        ("email too long",
         "email", "a" * 243 + "@example.test"),

        ("blank mission",
         "mission", "   "),

        ("mission too short",
         "mission", "abcd"),

        ("mission too long",
         "mission", "a" * 1001),

        ("too many causes",
         "causes", ["cleanup"] * 11),

        ("blank cause",
         "causes", ["   "]),

        ("cause too long",
         "causes", ["a" * 41]),

        ("null cause element",
         "causes", [None]),
    ]

    # Invalid POST and PUT field values.
    for method, endpoint in [
        ("POST", "/api/profiles"),
        ("PUT", "/api/profiles/{{ownerA}}"),
    ]:
        for label, field, value in invalid_fields:
            payload = dict(valid)
            payload[field] = value

            reject(
                label, method, endpoint,
                body=payload, field=field,
            )

        # Missing and explicitly null required fields.
        for field in valid:
            payload = dict(valid)
            del payload[field]

            reject(
                f"missing {field}",
                method, endpoint,
                body=payload, field=field,
            )

            payload = dict(valid)
            payload[field] = None

            reject(
                f"null {field}",
                method, endpoint,
                body=payload, field=field,
            )

    # PATCH validates supplied values only.
    for label, field, value in invalid_fields:
        reject(
            label,
            "PATCH",
            "/api/profiles/{{ownerA}}",
            body={field: value},
            field=field,
        )

    # Explicit null is rejected during deserialization.
    for field in valid:
        reject(
            f"explicit null {field}",
            "PATCH",
            "/api/profiles/{{ownerA}}",
            body={field: None},
        )

    # Strict JSON type validation.
    for field, value in [
        ("organizationName", 123),
        ("email", True),
        ("mission", 123),
        ("causes", [123]),
        ("causes", [True]),
        ("causes", "cleanup"),
    ]:
        payload = dict(valid)
        payload[field] = value

        reject(
            f"wrong JSON type for {field}",
            "POST",
            "/api/profiles",
            body=payload,
        )

    # Malformed JSON.
    for method, endpoint in [
        ("POST", "/api/profiles"),
        ("PUT", "/api/profiles/{{ownerA}}"),
        ("PATCH", "/api/profiles/{{ownerA}}"),
    ]:
        reject(
            "malformed JSON",
            method,
            endpoint,
            raw_body='{"organizationName":',
        )

    # Duplicate email conflicts.
    duplicate = dict(valid)
    duplicate["email"] = "{{emailB}}"

    reject(
        "duplicate email",
        "POST",
        "/api/profiles",
        body=duplicate,
        status=409,
    )

    reject(
        "replace with another organizer email",
        "PUT",
        "/api/profiles/{{ownerA}}",
        body=duplicate,
        status=409,
    )

    reject(
        "patch with another organizer email",
        "PATCH",
        "/api/profiles/{{ownerA}}",
        body={"email": "{{emailB}}"},
        status=409,
    )

    # Missing organizer resources.
    reject(
        "nonexistent organizer",
        "GET",
        "/api/profiles/{{missingId}}",
        status=404,
    )

    reject(
        "replace nonexistent organizer",
        "PUT",
        "/api/profiles/{{missingId}}",
        body=valid,
        status=404,
    )

    reject(
        "patch nonexistent organizer",
        "PATCH",
        "/api/profiles/{{missingId}}",
        body={"mission": "Updated organizer mission"},
        status=404,
    )



def build_shift_validation():
    group = folder(
        "06 - Volunteer Shift Validation",
        "Invalid shift requests, owner validation and errors.",
    )

    validation_guard(group)

    valid = {
        "title": "Validation Test Shift",
        "description": "Saturday 09:00 at the community center",
        "causeTags": ["cleanup"],
        "ownerId": "{{ownerA}}",
    }

    counter = 0

    def reject(label, method, endpoint, body=None,
               status=400, field=None, raw_body=None):

        nonlocal counter
        counter += 1

        # Collection variables representing IDs must be
        # serialized as JSON numbers, not JSON strings.
        if body is not None:
            raw_body = json.dumps(body)

            for key in [
                "ownerA", "ownerB", "ownerC", "missingId"
            ]:
                placeholder = "{{" + key + "}}"

                raw_body = raw_body.replace(
                    json.dumps(placeholder),
                    placeholder,
                )

        request(
            group,
            f"{counter:02d} {method} {label}",
            method,
            endpoint,
            status=status,
            raw_body=raw_body,
            tests=validation_error_tests(status, field),
        )

    invalid_fields = [
        ("blank title", "title", "   "),
        ("title too short", "title", "A"),
        ("title too long", "title", "A" * 101),

        ("blank description",
         "description", "   "),

        ("description too short",
         "description", "abcd"),

        ("description too long",
         "description", "a" * 1001),

        ("too many cause tags",
         "causeTags", ["cleanup"] * 11),

        ("blank cause tag",
         "causeTags", ["   "]),

        ("cause tag too long",
         "causeTags", ["a" * 41]),

        ("null cause tag element",
         "causeTags", [None]),

        ("zero owner ID", "ownerId", 0),
        ("negative owner ID", "ownerId", -1),
    ]

    # Invalid POST and PUT fields.
    for method, endpoint in [
        ("POST", "/api/listings"),
        ("PUT", "/api/listings/{{shiftA}}"),
    ]:
        for label, field, value in invalid_fields:
            payload = dict(valid)
            payload[field] = value

            reject(
                label, method, endpoint,
                body=payload, field=field,
            )

        # Missing and null required fields.
        for field in valid:
            payload = dict(valid)
            del payload[field]

            reject(
                f"missing {field}",
                method, endpoint,
                body=payload, field=field,
            )

            payload = dict(valid)
            payload[field] = None

            reject(
                f"null {field}",
                method, endpoint,
                body=payload, field=field,
            )

    # Invalid supplied PATCH fields.
    for label, field, value in invalid_fields:
        reject(
            label,
            "PATCH",
            "/api/listings/{{shiftA}}",
            body={field: value},
            field=field,
        )

    # Explicit PATCH null values.
    for field in valid:
        reject(
            f"explicit null {field}",
            "PATCH",
            "/api/listings/{{shiftA}}",
            body={field: None},
        )

    # Strict JSON type validation.
    wrong_types = [
        ("numeric title", "title", 123),
        ("boolean title", "title", True),
        ("numeric description", "description", 123),
        ("boolean description", "description", False),
        ("numeric tag", "causeTags", [123]),
        ("boolean tag", "causeTags", [True]),
        ("string instead of tag array",
         "causeTags", "cleanup"),
        ("decimal owner ID", "ownerId", 1.5),
        ("string owner ID", "ownerId", "1"),
        ("boolean owner ID", "ownerId", True),
        ("array owner ID", "ownerId", [1]),
        ("object owner ID", "ownerId", {"id": 1}),
    ]

    for method, endpoint in [
        ("POST", "/api/listings"),
        ("PUT", "/api/listings/{{shiftA}}"),
        ("PATCH", "/api/listings/{{shiftA}}"),
    ]:
        for label, field, value in wrong_types:

            payload = (
                {} if method == "PATCH" else dict(valid)
            )

            payload[field] = value

            reject(
                label, method, endpoint,
                body=payload,
            )

    # Malformed JSON.
    for method, endpoint in [
        ("POST", "/api/listings"),
        ("PUT", "/api/listings/{{shiftA}}"),
        ("PATCH", "/api/listings/{{shiftA}}"),
    ]:
        reject(
            "malformed JSON",
            method,
            endpoint,
            raw_body='{"title":',
        )

    # Nonexistent organizer references.
    missing_owner = dict(valid)
    missing_owner["ownerId"] = "{{missingId}}"

    reject(
        "create with nonexistent owner",
        "POST",
        "/api/listings",
        body=missing_owner,
        status=404,
    )

    reject(
        "replace with nonexistent owner",
        "PUT",
        "/api/listings/{{shiftA}}",
        body=missing_owner,
        status=404,
    )

    reject(
        "patch with nonexistent owner",
        "PATCH",
        "/api/listings/{{shiftA}}",
        body={
            "title": "Must not be persisted",
            "ownerId": "{{missingId}}",
        },
        status=404,
    )

    # Nonexistent volunteer shift resources.
    reject(
        "nonexistent volunteer shift",
        "GET",
        "/api/listings/{{missingId}}",
        status=404,
    )

    reject(
        "replace nonexistent volunteer shift",
        "PUT",
        "/api/listings/{{missingId}}",
        body=valid,
        status=404,
    )

    reject(
        "patch nonexistent volunteer shift",
        "PATCH",
        "/api/listings/{{missingId}}",
        body={"title": "Updated volunteer shift"},
        status=404,
    )

    reject(
        "filter by nonexistent organizer",
        "GET",
        "/api/listings/by-owner/{{missingId}}",
        status=404,
    )



def build_parameter_validation():
    group = folder(
        "07 - Parameter and Framework Validation",
        "Invalid path IDs, query parameters and HTTP errors.",
    )

    validation_guard(group)

    counter = 0

    valid_organizer = {
        "organizationName": "Validation Test Organizer",
        "email": "validation-{{runToken}}@example.test",
        "mission": "Organizes community volunteer activities",
        "causes": ["cleanup"],
    }

    valid_shift = shift_body(
        "Validation Test Shift",
        "Saturday 09:00 at the community center",
        ["cleanup"],
        "ownerA",
    )

    def reject(
        label,
        method,
        endpoint,
        status=400,
        field=None,
        body=None,
        raw_body=None,
        content_type="application/json",
        extra_tests="",
    ):
        nonlocal counter
        counter += 1

        request(
            group,
            f"{counter:02d} {method} {label}",
            method,
            endpoint,
            status=status,
            body=body,
            raw_body=raw_body,
            content_type=content_type,
            tests=(
                validation_error_tests(status, field)
                + extra_tests
            ),
        )

    # Invalid path identifiers.
    invalid_ids = [
        ("zero", "0"),
        ("negative", "-1"),
        ("alphabetic", "abc"),
        ("decimal", "1.5"),
        ("overflow", "9223372036854775808"),
    ]

    for label, value in invalid_ids:

        profile_path = "/api/profiles/" + value
        shift_path = "/api/listings/" + value

        reject(
            f"organizer ID {label}",
            "GET",
            profile_path,
            field="id",
        )

        reject(
            f"replace organizer ID {label}",
            "PUT",
            profile_path,
            body=valid_organizer,
            field="id",
        )

        reject(
            f"patch organizer ID {label}",
            "PATCH",
            profile_path,
            body={},
            field="id",
        )

        reject(
            f"shift ID {label}",
            "GET",
            shift_path,
            field="id",
        )

        reject(
            f"replace shift ID {label}",
            "PUT",
            shift_path,
            raw_body=valid_shift,
            field="id",
        )

        reject(
            f"patch shift ID {label}",
            "PATCH",
            shift_path,
            body={},
            field="id",
        )

        reject(
            f"owner path ID {label}",
            "GET",
            "/api/listings/by-owner/" + value,
            field="ownerId",
        )

    # Invalid pagination on all five collection routes.
    collection_routes = [
        ("organizer collection", "/api/profiles"),
        (
            "organizer search",
            "/api/profiles/search?tag={{tag}}",
        ),
        ("shift collection", "/api/listings"),
        (
            "shift search",
            "/api/listings/search?tag={{tag}}",
        ),
        (
            "owner-filtered shifts",
            "/api/listings/by-owner/{{ownerA}}",
        ),
    ]

    invalid_parameters = [
        ("page", "-1"),
        ("page", "abc"),
        ("page", "1.5"),
        ("page", "2147483648"),

        ("size", "0"),
        ("size", "-1"),
        ("size", "101"),
        ("size", "abc"),
        ("size", "1.5"),
        ("size", "2147483648"),
    ]

    for label, endpoint in collection_routes:

        separator = "&" if "?" in endpoint else "?"

        for field, value in invalid_parameters:
            reject(
                f"{label} invalid {field}={value}",
                "GET",
                endpoint + separator + field + "=" + value,
                field=field,
            )

    # Invalid search parameters.
    for label, endpoint in [
        ("organizer", "/api/profiles/search"),
        ("shift", "/api/listings/search"),
    ]:
        reject(
            f"{label} search missing tag",
            "GET",
            endpoint,
            field="tag",
        )

        reject(
            f"{label} search empty tag",
            "GET",
            endpoint + "?tag=",
            field="tag",
        )

        reject(
            f"{label} search whitespace tag",
            "GET",
            endpoint + "?tag=%20%20%20",
            field="tag",
        )

        # Length is checked after trimming in the controller.
        reject(
            f"{label} search tag too long",
            "GET",
            endpoint + "?tag=" + "a" * 41,
        )

    # Missing request bodies.
    for label, method, endpoint in [
        ("organizer create", "POST", "/api/profiles"),
        (
            "organizer replace",
            "PUT",
            "/api/profiles/{{ownerA}}",
        ),
        (
            "organizer patch",
            "PATCH",
            "/api/profiles/{{ownerA}}",
        ),
        ("shift create", "POST", "/api/listings"),
        (
            "shift replace",
            "PUT",
            "/api/listings/{{shiftA}}",
        ),
        (
            "shift patch",
            "PATCH",
            "/api/listings/{{shiftA}}",
        ),
    ]:
        reject(
            f"{label} missing request body",
            method,
            endpoint,
            raw_body="",
        )

    # Unsupported HTTP methods.
    # These routes do not support POST on individual resources.
    allow_header_test = """
pm.test("Allow response header is present", function () {
    const allow = pm.response.headers.get("Allow");
    pm.expect(allow).to.be.a("string");
    pm.expect(allow.split(",").map(v => v.trim()))
        .to.include("GET");
});
"""

    reject(
        "unsupported method on organizer resource",
        "POST",
        "/api/profiles/{{ownerA}}",
        status=405,
        body={},
        extra_tests=allow_header_test,
    )

    reject(
        "unsupported method on shift resource",
        "POST",
        "/api/listings/{{shiftA}}",
        status=405,
        body={},
        extra_tests=allow_header_test,
    )

    # Unsupported request content types.
    for label, endpoint in [
        ("organizer", "/api/profiles"),
        ("shift", "/api/listings"),
    ]:
        reject(
            f"{label} unsupported content type",
            "POST",
            endpoint,
            status=415,
            raw_body="Unsupported plain text request",
            content_type="text/plain",
        )



def build_failed_write_integrity():
    group = folder(
        "08 - Failed Write Integrity",
        "Verify all persisted fields, counts, tags and "
        "owner relationships after rejected requests.",
    )

    validation_guard(group)

    # Verify all organizer fields.

    request(
        group,
        "01 GET organizer A unchanged",
        "GET",
        "/api/profiles/{{ownerA}}",
        tests=organizer_tests(
            "ownerA",
            "River Cleanup Collective Updated",
            "emailA",
            "Coordinates weekend environmental projects",
            ["cleanup", 'cv.get("tag")'],
        ),
    )

    request(
        group,
        "02 GET organizer B unchanged",
        "GET",
        "/api/profiles/{{ownerB}}",
        tests=organizer_tests(
            "ownerB",
            "Community Volunteer Network",
            "emailB",
            "Coordinates community volunteers",
            ["community", 'cv.get("tag")'],
        ),
    )

    request(
        group,
        "03 GET organizer C unchanged",
        "GET",
        "/api/profiles/{{ownerC}}",
        tests=organizer_tests(
            "ownerC",
            "Neighborhood Support Group",
            "emailC",
            "Supports neighborhood improvement",
            ["education"],
        ),
    )

    # Verify all volunteer shift fields.

    request(
        group,
        "04 GET shift A unchanged",
        "GET",
        "/api/listings/{{shiftA}}",
        tests=shift_tests(
            "shiftA",
            "Riverside sorting shift Updated",
            "Sunday 11:00 at the west entrance",
            ["cleanup", 'cv.get("tag")'],
            "ownerA",
        ),
    )

    request(
        group,
        "05 GET shift B unchanged",
        "GET",
        "/api/listings/{{shiftB}}",
        tests=shift_tests(
            "shiftB",
            "Park cleanup shift",
            "Sunday 08:00 at the park entrance",
            ["cleanup", 'cv.get("tag")'],
            "ownerA",
        ),
    )

    request(
        group,
        "06 GET shift C unchanged",
        "GET",
        "/api/listings/{{shiftC}}",
        tests=shift_tests(
            "shiftC",
            "Community tutoring shift",
            "Monday 10:00 at the community center",
            ["education"],
            "ownerB",
        ),
    )

    # Verify that rejected creates did not insert records.

    request(
        group,
        "07 GET exactly three organizers remain",
        "GET",
        "/api/profiles",
        tests=page_tests(
            0, 10, 3,
            fixture_ids("ownerA", "ownerB", "ownerC"),
        ),
    )

    request(
        group,
        "08 GET exactly three shifts remain",
        "GET",
        "/api/listings",
        tests=page_tests(
            0, 10, 3,
            fixture_ids("shiftA", "shiftB", "shiftC"),
        ),
    )

    # Verify that rejected updates did not alter tags.

    request(
        group,
        "09 GET organizer tag relationships unchanged",
        "GET",
        "/api/profiles/search?tag={{tag}}",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("ownerA", "ownerB"),
        ),
    )

    request(
        group,
        "10 GET shift tag relationships unchanged",
        "GET",
        "/api/listings/search?tag={{tag}}",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("shiftA", "shiftB"),
        ),
    )

    # Verify that rejected updates did not change owners.

    request(
        group,
        "11 GET organizer A ownership unchanged",
        "GET",
        "/api/listings/by-owner/{{ownerA}}",
        tests=page_tests(
            0, 10, 2,
            fixture_ids("shiftA", "shiftB"),
        ),
    )

    request(
        group,
        "12 GET organizer B ownership unchanged",
        "GET",
        "/api/listings/by-owner/{{ownerB}}",
        tests=page_tests(
            0, 10, 1,
            fixture_ids("shiftC"),
        ),
    )

    request(
        group,
        "13 GET organizer C still has no shifts",
        "GET",
        "/api/listings/by-owner/{{ownerC}}",
        tests=page_tests(
            0, 10, 0, "[]",
        ),
    )


    # Resolve dynamic tag expressions in integrity tests.
    corrected = 0

    for item in group["item"]:
        for event in item.get("event", []):
            if event["listen"] != "test":
                continue

            lines = event["script"]["exec"]

            for index, line in enumerate(lines):
                if (
                    "const expectedCauses" not in line
                    and "const expectedTags" not in line
                ):
                    continue

                old = """'cv.get("tag")'"""
                new = """cv.get("tag")"""

                if old in line:
                    lines[index] = line.replace(old, new)
                    corrected += 1

    if corrected != 4:
        raise RuntimeError(
            f"Expected 4 dynamic tag corrections, "
            f"found {corrected}."
        )



def main():
    build_baseline()
    build_organizers()
    build_shifts()
    build_pagination()
    build_organizer_validation()
    build_shift_validation()
    build_parameter_validation()
    build_failed_write_integrity()

    OUTPUT.write_text(
        json.dumps(COLLECTION, indent=2, ensure_ascii=False)
        + "\n",
        encoding="utf-8",
    )

    count = sum(
        len(group["item"])
        for group in COLLECTION["item"]
    )

    print(f"Generated: {OUTPUT.name}")
    print(f"Folders: {len(COLLECTION['item'])}")
    print(f"Requests: {count}")
    print(f"File size: {OUTPUT.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
