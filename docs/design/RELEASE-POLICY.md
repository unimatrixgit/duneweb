# Release policy

Current development version: **Alpha 1.0.1.0 — Clans & Pillage**.

The owner approved the jump from 1.0.0.7 to 1.0.1.0. Development iterations use
the intervening versions; the .9 release is the regular Sunday milestone.
**31 December 2026 at midnight, Europe/Brussels** is the public go-live milestone,
outside the Sunday cadence. The owner assigned the web/ingame go-live publication
and restart to that date, explicitly NOT to 17 November or the next midnight.
Do not perform an ingame deployment or restart now based on that future request.
Do not infer a specific go-live version or promote
automatically to Beta from the date alone.

**1.9.9.9 is the final Alpha version.** A later phase requires an explicit
stage transition, not a version edit that silently changes the release stage.

The existing Menu badges page owns the header version alongside badge controls.
Only its existing 4.1/Big Four authority (including the verified Owner alias)
can publish the release version. News publishers retain header-badge access
without gaining release-version access. All headers read the central public
menu metadata, with release.json as the offline/service-unavailable fallback.
Version and badge writes share the existing revision, storage and audit system;
neither may overwrite the other. Dates here are release policy, not permission
to bypass CI, checks or live verification.
