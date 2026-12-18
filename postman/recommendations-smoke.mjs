import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { setTimeout } from "node:timers/promises";

const base = process.env.EWM_BASE_URL ?? "http://localhost:8080";

async function request(path, { method = "GET", body, user, status = 200 } = {}) {
    const headers = {};
    if (body !== undefined) headers["Content-Type"] = "application/json";
    if (user !== undefined) headers["X-EWM-USER-ID"] = user;
    const result = await fetch(base + path, {
        method, headers, body: body === undefined ? undefined : JSON.stringify(body),
        signal: AbortSignal.timeout(15000),
    });
    const content = await result.text();
    assert.equal(result.status, status, method + " " + path + ": " + content);
    return content ? JSON.parse(content) : undefined;
}

async function waitFor(read, predicate, description) {
    for (let attempt = 0; attempt < 45; attempt++) {
        const value = await read();
        if (predicate(value)) return value;
        await setTimeout(1000);
    }
    throw new Error("Timed out waiting for " + description);
}

const key = randomUUID().slice(0, 8);
const user = async name => (await request("/admin/users", {
    method: "POST", status: 201, body: { name, email: name.toLowerCase() + "-" + key + "@example.org" },
})).id;
const owner = await user("Owner");
const reader = await user("Reader");
const neighbor = await user("Neighbor");
const category = (await request("/admin/categories", {
    method: "POST", status: 201, body: { name: "Recommendations " + key },
})).id;

async function event(title) {
    const eventDate = new Date(Date.now() + 3 * 86400000).toISOString().slice(0, 19).replace("T", " ");
    const { id } = await request("/users/" + owner + "/events", {
        method: "POST", status: 201, body: {
            title, category, eventDate, annotation: "Annotation for recommendations", description: "Smoke-test event description",
            location: { lat: 55, lon: 37 }, participantLimit: 0,
        },
    });
    await request("/admin/events/" + id, { method: "PATCH", body: { stateAction: "PUBLISH_EVENT" } });
    return id;
}

const viewed = await event("Viewed " + key);
const unseen = await event("Unseen " + key);
assert.deepEqual(await request("/events/recommendations", { user: reader }), []);
await request("/events/" + viewed, { status: 400 });
await request("/events/" + viewed, { user: reader });
await request("/events/" + viewed, { user: reader });
await request("/events/" + viewed, { user: neighbor });
await request("/users/" + neighbor + "/requests?eventId=" + unseen, { method: "POST", status: 201 });
await request("/events/" + unseen + "/like", { method: "PUT", user: reader, status: 400 });

const path = "/events?categories=" + category + "&sort=RATING";
const list = await waitFor(
    () => request(path),
    items => [viewed, unseen].every(id => items.some(item => item.id === id && Math.abs(item.rating - 0.8) < 0.00001)),
    "deduplicated views and registration rating",
);
assert.ok(list.every(item => !Object.hasOwn(item, "views")));
const recommendations = await waitFor(
    () => request("/events/recommendations", { user: reader }),
    items => items.some(item => item.id === unseen),
    "the related unseen event",
);
assert.ok(recommendations.every(item => item.id !== viewed));
console.log("Verified action publication, deduplication, rating and recommendations through Gateway.");
