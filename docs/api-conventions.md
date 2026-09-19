# API Conventions

- Base path: /api
- Resources: plural nouns — /api/hotels, /api/cities/{id}
- Auth header: Authorization: Bearer <jwt>
- Pagination: ?page=0&size=20&sort=name,asc
  Response: { content, page, size, totalElements, totalPages }
- Error shape: { timestamp, status, error, message, path, fieldErrors[] }
- Codes: 200 / 201 / 204, 400 validation, 401 unauthenticated,
  403 forbidden, 404 not found, 409 conflict
