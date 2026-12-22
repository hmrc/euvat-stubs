# euvat-stubs

This repo is for EUVAT core and filing stub data to be used especially in staging environment without connecting to
RDS database to retrieve dummy data.

The client exchange proxy stub responds to `GET /euvat-stubs/client-exchange-proxy/EUVAT/:credentialId/:agentId/clientlist`
with XML process wait times (`browserInterval` 8000 ms and business service intervals of 1000 and 2000 ms).

The agent client list stub accepts `GET /euvat-stubs/agent/client-list?start=0&count=10` with an
`Authorization: Bearer <token>` header. It retrieves the credential ID from HMRC Auth
using that token and selects a fixed client dataset:

| credId | Total clients | Comments  | 
| --- | ---: |---|
|`cred001`| 0 | `no-clients` |
|`cred002`  | 5 | `fewer-clients` |
|`cred003` | 10 | `exact-clients`|
|`cred004`| 30 | `many-clients`|

These scenarios correspond to fewer than, exactly, and more than the default page size of 10.
An unrecognised credential ID selects the existing dataset of 100 clients. `start` defaults to 0,
`count` defaults to 10, and `totalCount` reports the dataset size rather than the page size.
Configure the test user's Auth credentials with the corresponding ID; the token itself is not the ID.

### License

This code is open source software licensed under
the [Apache 2.0 License]("http://www.apache.org/licenses/LICENSE-2.0.html").