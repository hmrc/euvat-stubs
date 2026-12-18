# euvat-stubs

This repo is for EUVAT core and filing stub data to be used especially in staging environment without connecting to
RDS database to retrieve dummy data.

The client exchange proxy stub responds to `GET /euvat-stubs/client-exchange-proxy/EUVAT/:credentialId/:agentId/clientlist`
with XML process wait times (`browserInterval` 8000 ms and business service intervals of 1000 and 2000 ms).

### License

This code is open source software licensed under
the [Apache 2.0 License]("http://www.apache.org/licenses/LICENSE-2.0.html").