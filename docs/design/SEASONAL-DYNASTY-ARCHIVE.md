# Seasonal dynasty archive — future design

User idea, 17 November 2026. Preserve for the season implementation round; do not interrupt the current web publication.

- For imperial-key/royal clans, capture the final Ruler, Consort and Heir at season close.
- Snapshot their then-current fictional names, titles and portraits. Preserve portrait content or an immutable asset reference, not only a mutable avatar URL.
- Allow previous generations to be added to a Royal Line / Dynasty Archive on the public genealogy.
- At the new season, allow a new fictional ruler name. Reusing a ruler name within that dynasty receives a regnal ordinal: II, III, IV, etc.
- Snapshots are historical records and never current authority. Account identity, login and current deed rights remain separate.
- Season-close capture must be idempotent so retrying the same close cannot create a duplicate generation or increment the ordinal twice.
- Exact season rollover, key carryover and new-deed rules remain future work.

Season rollover clarification: carry over keyed clans (Original/Keyed and Royal); Basic clans are not carried over. Export eligible clan identity/deeds and the dynasty archive before creating the clean season database, then restore the selected carryover. This is future rollover design only, not authorisation to wipe the current/shared production database. Exact account, bank, claim and economy retention belongs to the eventual rollover specification.
