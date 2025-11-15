# Stream Faker Improvement TODOs

## Schema Validation / Fail Fast
- [x] Add a `/api/schemas/validate` endpoint that runs `SchemaParser` and returns structured errors without registering the schema
- [x] Provide a CLI/`validate-schema.sh` helper that runs the same validation locally and integrate it into `create-stream.sh` before uploading
- [ ] Surface validation feedback in the Admin UI and document how to run validation in CI/CD pipelines

## Simplified Packaging / Orchestration
- [ ] Deliver a one-command deployment experience (e.g., prebuilt docker-compose profile or Helm chart) that pulls published images without local builds
- [ ] Create a launcher script/CLI (`json-stream-faker up`) that checks prerequisites, provisions Kafka/ZooKeeper/Generator/UI, and sets sane defaults via `.env`
- [ ] Update `docs/usage.md` with the new workflow so client teams have a “golden path” for bringing up the stack
