# M3 and Trips — evaluation checklist

This records the state of the backend work; it does not claim official module
points. The subject PDF and a working frontend demonstration are still needed
to establish which modules satisfy the evaluation criteria.

- [x] Limit trip dates to 366 inclusive days to bound the generated day list.
- [x] Add service tests for trip ownership, invalid dates and NOTE references.
- [ ] Test trip item cross-city checks, ordering and concurrent updates against PostgreSQL.
- [x] Test unauthenticated access, trip ownership and wrong-city hotel over HTTP with PostgreSQL.
- [ ] Verify Trips localization and the full draft contract, including optional-field updates.
- [ ] Integrate catalog and Trips with the frontend and demonstrate the end-to-end journey.
- [x] Apply and validate Flyway V1–V14 in a fresh isolated PostgreSQL schema.
- [ ] Verify current CI for the final commit and the deployed application.
- [ ] Map the finished work to the official subject modules and their exact requirements.

Items marked done describe code and test additions, not a claim that the whole
feature has passed evaluation. Record the test run and environment in the handoff.
