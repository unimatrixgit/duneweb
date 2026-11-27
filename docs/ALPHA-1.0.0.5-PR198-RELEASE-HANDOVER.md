# Alpha 1.0.0.5 — PR #198 release handover (2026-11-12)

## Freeze and scope

**Feature freeze: no more additions.** Source: [PR #198](https://www.dunerealms.com/git/unimatrix/MC/pulls/198), branch `fix/website-integrations-20261111`, tested head `86496ebbb1c6b8124777bb1a547c952eacf8f361`. This handover PR is documentation-only and does not merge or replace PR #198.

## Verified build

On the isolated checkout at the exact head above, `corepack pnpm run build` succeeded and packaged **541 website assets**. `node scripts/test-constrained.mjs` passed **340/340** tests. The build left the authored navigation source unchanged. No Minecraft plugin, production database, world, or live service was modified.

## Release blockers / verification gaps

1. The constrained suite deliberately **excludes** `content-removal.test.mjs`, `node-host.test.mjs`, and `worker.test.mjs` because the isolated runner is memory-limited. The normal CI runs `pnpm test`, not the constrained suite; full CI is **not verified green**.
2. The Forgejo web workflow `.forgejo/workflows/web-deploy.yml` contains **two consecutive deployment SSH steps**. Review and correct the release workflow in a separately authorized change before triggering production; avoid deploying twice.
3. Live database migration, native Kit Exchange purchase/redeem/claim response compatibility, receipt persistence, and Java/Bedrock in-game delivery remain unverified. Keep `kit-policy-v2-publish-enabled` and `kit-legendary-upgrade-delivery-ready` disabled until staging acceptance.
4. The existing workflow deploys on a successful `main` push after CI. Merging PR #198 would therefore be a **production deployment action**; review CI, backup and rollback before merging.

## Safe release sequence

1. Freeze and review PR #198; check for other agents' commits and verify the exact head before release.
2. Run full `pnpm test` on a runner with adequate memory and resolve all failures; validate the 541-asset build and inspect its artifact.
3. Confirm database backup, service health, deployment key, release gates, and rollback procedure; review the duplicate SSH deploy steps.
4. Test linked account, checkout idempotency, order receipts, redemption and claims against a staging native API. Do not enable game delivery gates without actual plugin integration verification.
5. Only then approve and merge PR #198, monitor CI and the single intended deployment, and verify website/CP smoke tests. Roll back on failed health checks.

## Deployment status

**NOT DEPLOYED.** No merge, live SSH action, production release or gate activation was performed as part of this handover. This document records the release decision and outstanding blockers rather than declaring the release safe.
