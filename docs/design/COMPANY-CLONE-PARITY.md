# Company clone parity and Royal mailbox rollout

Company emblems reuse Clan raster normalization, size limits and version checks.
Actual Company and active political deeds appear in holdings; Daughter entities
includes both Company and Clan relationships. These views grant no permissions.

Protected political offices receive an automatically consumed staff Royal key.
Membership follows current office terms; political decision keys remain separate.

Company mail reuses the existing mail engine and pinned original origins.
Standalone Companies work without owning a Clan. Created subsidiaries inherit
the mother's mailbox; acquired entities retain their previous mailbox origin.
Company creation triggers provisioning and the existing reconciler retries it.
No message contents are moved or deleted. Full transfer execution is separate work.

Unicorp's explicitly authorised rollout checks its unique name, active deed,
owner unimatrix999 and previously consumed original COM key. One staff Company
Royal key upgrades its deed and queues a separate mailbox. The mail reconciler
provisions it; repeats create no duplicate key or mailbox. Revocation or lost
Royal standing denies separate mailbox access. Mismatches remain pending rather
than interrupting the website. No Minecraft changes are included.

scripts/provision-unicorp-royal-mail.mjs checks by default; --apply performs the
approved rollout. CP startup and the mail reconciler use the same implementation.
General Royal mailbox settings and Company claims remain separate pending work.
