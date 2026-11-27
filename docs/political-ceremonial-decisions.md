# Funded ceremonial POL decisions

IMP-04 publishes to the existing Imperial proclamation archive. IMP-09,
ATR-03 and COR-03 display cosmetic recognitions through the existing profile
honours component for 30 days. They grant no rank, appointment, vote or game
permission. House recognition requires a different active player currently in
that House; Imperial recognition permits another active player from any House.
Renewals replace the displayed recognition of the same kind. A revoked grant
is excluded. Recognition remains valid after the issuer's term ends.

The shared fixed policy matches the decision catalogue:

| Decision | Rep level | DM from office account | Rep XP | Office cooldown |
| --- | ---: | ---: | ---: | --- |
| IMP-04 | 5 | 1,000 | 100 | 6 hours |
| IMP-09 | 20 | 5,000 | 300 | 48 hours |
| ATR-03 | 20 | 2,500 | 300 | 72 hours |
| COR-03 | 20 | 2,500 | 300 | 72 hours |

The active royal office charter and unambiguous elected holder are checked
inside the transaction. Staff status never substitutes for the elected deed.
The office charter serialises decisions across successors. The source must
be an active, authorised ordinary account of the exact office; personal and
unrelated accounts cannot fund these actions. Fees go to the existing tax
treasury through the ordinary double-entry Postbank posting method.

Key issuance, financial entries, proclamation/recognition, fixed Reputation XP
and decision journal commit together. A mismatched reused request fails;
identical retries return the saved receipt without another charge or award.
A different MySQL host or nontransactional table fails closed. No cross-host
compensation or secondary tunnel is introduced. The transaction-store option
on entity-state keys is limited to the system issuer's political-decision
scope. All other entity-state transaction injection remains rejected.

The existing proclamation editor and its Imperial POST route delegate to this
consumer; they cannot bypass its price, Reputation requirement or cooldown.
Other proclamation scopes retain their ordinary publishing behaviour.

Verification includes atomic rollback after payment/publication/XP writes,
concurrent identical retries, office succession cooldown, revoked charter,
House target eligibility, expiry boundaries, profile escaping, old publisher
routing, unknown input fields, origin checks and cross-host rejection.
Production validation must be read-only; no honours or charges are created as
deployment probes.
