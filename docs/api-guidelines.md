# KrishiSaarthi Backend API Guidelines

These conventions apply to every backend module in the shared Spring Boot application.

## Successful responses

Use `com.krishisaarthi.backend.common.api.ApiResponse<T>` for successful REST responses.

Example:

```json
{
  "success": true,
  "message": "Farmer profile retrieved successfully",
  "data": {
    "id": "..."
  },
  "timestamp": "2026-12-25T10:00:00Z"
}
```

Use `ApiResponse.success(message, data)` when returning a payload and
`ApiResponse.success(message)` for successful operations with no payload.

## Error responses

Use exceptions handled by
`com.krishisaarthi.backend.common.exception.GlobalExceptionHandler`.
Do not create another `@ControllerAdvice` for an individual feature module.

Example:

```json
{
  "timestamp": "2026-12-25T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/v1/farmers",
  "fieldErrors": {
    "name": "Name is required"
  }
}
```

Use `ResourceNotFoundException` when a requested domain resource does not exist.
Keep unexpected exception details and stack traces in server logs; do not expose them
in client-facing responses.

## Validation

- Put Jakarta Bean Validation annotations on request DTOs.
- Use `@Valid` on request bodies.
- Use method-level validation where needed.
- Do not rely on frontend validation as the only validation layer.

## HTTP status conventions

| Situation | Status |
|---|---:|
| Successful read/update | 200 |
| Resource created | 201 |
| Successful delete with no body | 204 |
| Invalid request or validation failure | 400 |
| Authentication required | 401 |
| Authenticated but not authorized | 403 |
| Resource not found | 404 |
| Unsupported HTTP method | 405 |
| Conflict with existing data | 409 |
| Unexpected server error | 500 |

## OpenAPI

- Document controller operations with useful summaries and response descriptions.
- Use request and response DTOs instead of exposing JPA entities.
- Keep endpoint paths versioned under `/api/v1`.
- Swagger UI is available at `/swagger-ui.html` and the OpenAPI JSON at `/v3/api-docs`
  when permitted by the active security configuration.

## Module ownership

- Member 1 owns shared API conventions, common exceptions, security configuration,
  infrastructure and integration boundaries.
- Member 2 owns the assistant and knowledge modules.
- Member 3 owns the scheme module.
- Feature modules must reuse these shared conventions.
