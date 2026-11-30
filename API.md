# VMS REST API Documentation

Base URLs:
- `/api/vehicles`
- `/api/drivers`

---

## Overview

The Vehicle Management System (VMS) provides REST endpoints for managing vehicle inventory, driver records, and vehicle-driver assignments. All requests and responses use JSON (`application/json`).

### Status Enums

#### Vehicle Status Enum
Vehicle status is managed using the `VehicleStatus` enum with exactly three permitted values:
- `ACTIVE`
- `INACTIVE`
- `MAINTENANCE`

#### Driver Status Enum
Driver status is managed using the `DriverStatus` enum with two permitted values:
- `ACTIVE`
- `INACTIVE`

Status values are stored as strings (`EnumType.STRING`) in the database. Any invalid status value in request bodies or query parameters will result in a `400 Bad Request` containing the standard `ErrorResponse`.

### Standard Error Response Format
All error responses adhere to the following schema:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "vehicleNumber: Vehicle number is required",
  "path": "/api/vehicles",
  "timestamp": "2026-11-11T12:00:00Z"
}
```

---

## Vehicle Endpoints

### 1. Create Vehicle
Creates a new vehicle record in the system. Optionally assigns a driver by `driverId`.

- **Method**: `POST`
- **Path**: `/api/vehicles`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Request Body**:
  ```json
  {
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Corp",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16",
    "status": "ACTIVE",
    "driverId": 1
  }
  ```
  *Validation Rules*:
  - `vehicleNumber`: Required (non-blank, max 50 chars, unique)
  - `company`: Required (non-blank, max 100 chars)
  - `type`: Required (non-blank, max 50 chars)
  - `brand`: Required (non-blank, max 100 chars)
  - `model`: Required (non-blank, max 100 chars)
  - `status`: Required (`VehicleStatus` enum: `ACTIVE`, `INACTIVE`, `MAINTENANCE`)
  - `driverId`: Optional (Long, must exist and not be already assigned to another vehicle)

- **Response**: `201 Created`
  ```json
  {
    "id": 1,
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Corp",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16",
    "status": "ACTIVE",
    "driverId": 1,
    "driverName": "John Doe"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure (missing or blank fields, invalid `status` enum value, exceeded field lengths)
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Driver specified by `driverId` does not exist
  - `409 Conflict`: Vehicle number already exists in the system, or driver is already assigned to a vehicle

---

### 2. List All Vehicles (Paged & Filtered)
Retrieves a paginated and filterable list of vehicle records.

- **Method**: `GET`
- **Path**: `/api/vehicles`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Query Parameters**:
  | Parameter | Type | Required | Default | Description |
  |---|---|---|---|---|
  | `q` | String | No | - | Case-insensitive partial search on `vehicleNumber`, `company`, `brand`, and `model`. |
  | `status` | String (enum) | No | - | Filter by vehicle status (`ACTIVE`, `INACTIVE`, `MAINTENANCE`). Invalid status returns `400 Bad Request`. |
  | `type` | String | No | - | Exact type match (case-insensitive). |
  | `sortBy` | String | No | `id` | Whitelisted field to sort by: `vehicleNumber`, `company`, `brand`, `model`, `status`, `id`. Any other value returns `400 Bad Request`. |
  | `sortDir` | String | No | `asc` | Sort direction: `asc` or `desc` (case-insensitive). |
  | `page` | Integer | No | `0` | Zero-based page index. Must be `>= 0`. |
  | `size` | Integer | No | `10` | Page size. Must be between `1` and `100`. |

- **Response**: `200 OK`
  ```json
  {
    "content": [
      {
        "id": 1,
        "vehicleNumber": "DHK-11-2233",
        "company": "Acme Corp",
        "type": "Truck",
        "brand": "Volvo",
        "model": "FH16",
        "status": "ACTIVE",
        "driverId": 1,
        "driverName": "John Doe"
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1
  }
  ```

---

### 3. Get Vehicle by ID
Retrieves details of a single vehicle by its ID.

- **Method**: `GET`
- **Path**: `/api/vehicles/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the vehicle
- **Response**: `200 OK`
  ```json
  {
    "id": 1,
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Corp",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16",
    "status": "ACTIVE",
    "driverId": 1,
    "driverName": "John Doe"
  }
  ```
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: No vehicle exists with the specified ID

---

### 4. Update Vehicle
Updates an existing vehicle record by its ID. Allows changing or clearing (`null`) the assigned driver.

- **Method**: `PUT`
- **Path**: `/api/vehicles/{id}`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the vehicle to update
- **Request Body**:
  ```json
  {
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Logistics",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16 2026",
    "status": "MAINTENANCE",
    "driverId": null
  }
  ```
- **Response**: `200 OK`
  ```json
  {
    "id": 1,
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Logistics",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16 2026",
    "status": "MAINTENANCE",
    "driverId": null,
    "driverName": null
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure in payload fields or invalid `status` enum value
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle or specified driver does not exist
  - `409 Conflict`: Specified `vehicleNumber` already exists or driver is already assigned to another vehicle

---

### 5. Assign / Unassign Driver to Vehicle
Assigns, changes, or unassigns a driver for a vehicle.

- **Method**: `PUT`
- **Path**: `/api/vehicles/{id}/driver`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the vehicle
- **Request Body**:
  ```json
  {
    "driverId": 2
  }
  ```
  *(To unassign, pass `"driverId": null`)*
- **Response**: `200 OK`
  ```json
  {
    "id": 1,
    "vehicleNumber": "DHK-11-2233",
    "company": "Acme Logistics",
    "type": "Truck",
    "brand": "Volvo",
    "model": "FH16 2026",
    "status": "ACTIVE",
    "driverId": 2,
    "driverName": "Alice Smith"
  }
  ```
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified ID or driver with specified `driverId` does not exist
  - `409 Conflict`: Driver is already assigned to another vehicle

---

### 6. Delete Vehicle
Deletes a vehicle record from the system by its ID.

- **Method**: `DELETE`
- **Path**: `/api/vehicles/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the vehicle to delete
- **Response**: `204 No Content`
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified ID does not exist

---

## Driver Endpoints

Base URL: `/api/drivers`

### 1. Create Driver
Creates a new driver record in the system.

- **Method**: `POST`
- **Path**: `/api/drivers`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Request Body**:
  ```json
  {
    "fullName": "John Doe",
    "phone": "+1-555-123-4567",
    "email": "john.doe@example.com",
    "licenseNumber": "DL-12345678",
    "licenseExpiryDate": "2028-12-31",
    "status": "ACTIVE"
  }
  ```
  *Validation Rules*:
  - `fullName`: Required (non-blank, max 100 chars)
  - `phone`: Required (non-blank, max 50 chars)
  - `email`: Optional (valid email format if provided, max 100 chars)
  - `licenseNumber`: Required (non-blank, max 50 chars, unique)
  - `licenseExpiryDate`: Required (ISO date `YYYY-MM-DD`)
  - `status`: Required (`DriverStatus` enum: `ACTIVE`, `INACTIVE`)

- **Response**: `201 Created`
  ```json
  {
    "id": 1,
    "fullName": "John Doe",
    "phone": "+1-555-123-4567",
    "email": "john.doe@example.com",
    "licenseNumber": "DL-12345678",
    "licenseExpiryDate": "2028-12-31",
    "status": "ACTIVE"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure (missing required fields, invalid email format, invalid `status` enum)
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `409 Conflict`: License number already exists in the system

---

### 2. List All Drivers (Paged & Filtered)
Retrieves a paginated and searchable list of driver records.

- **Method**: `GET`
- **Path**: `/api/drivers`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Query Parameters**:
  | Parameter | Type | Required | Default | Description |
  |---|---|---|---|---|
  | `q` | String | No | - | Case-insensitive partial search across `fullName`, `phone`, and `licenseNumber`. |
  | `status` | String (enum) | No | - | Filter by driver status (`ACTIVE`, `INACTIVE`). |
  | `sortBy` | String | No | `id` | Whitelisted field to sort by: `fullName`, `phone`, `email`, `licenseNumber`, `licenseExpiryDate`, `status`, `id`. Any other value returns `400 Bad Request`. |
  | `sortDir` | String | No | `asc` | Sort direction: `asc` or `desc` (case-insensitive). |
  | `page` | Integer | No | `0` | Zero-based page index. Must be `>= 0`. |
  | `size` | Integer | No | `10` | Page size. Must be between `1` and `100`. |

- **Response**: `200 OK`
  ```json
  {
    "content": [
      {
        "id": 1,
        "fullName": "John Doe",
        "phone": "+1-555-123-4567",
        "email": "john.doe@example.com",
        "licenseNumber": "DL-12345678",
        "licenseExpiryDate": "2028-12-31",
        "status": "ACTIVE"
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1
  }
  ```

---

### 3. Get Driver by ID
Retrieves details of a single driver by primary key ID.

- **Method**: `GET`
- **Path**: `/api/drivers/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the driver
- **Response**: `200 OK`
  ```json
  {
    "id": 1,
    "fullName": "John Doe",
    "phone": "+1-555-123-4567",
    "email": "john.doe@example.com",
    "licenseNumber": "DL-12345678",
    "licenseExpiryDate": "2028-12-31",
    "status": "ACTIVE"
  }
  ```
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: No driver exists with the specified ID

---

### 4. Update Driver
Updates an existing driver record by ID.

- **Method**: `PUT`
- **Path**: `/api/drivers/{id}`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the driver to update
- **Request Body**:
  ```json
  {
    "fullName": "Johnathan Doe",
    "phone": "+1-555-987-6543",
    "email": "jdoe@example.com",
    "licenseNumber": "DL-12345678",
    "licenseExpiryDate": "2029-06-30",
    "status": "ACTIVE"
  }
  ```
- **Response**: `200 OK`
  ```json
  {
    "id": 1,
    "fullName": "Johnathan Doe",
    "phone": "+1-555-987-6543",
    "email": "jdoe@example.com",
    "licenseNumber": "DL-12345678",
    "licenseExpiryDate": "2029-06-30",
    "status": "ACTIVE"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure in payload fields or invalid `status` enum value
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Driver with specified ID does not exist
  - `409 Conflict`: Specified `licenseNumber` is already assigned to another driver

---

### 5. Delete Driver
Deletes a driver record by ID. Deleting a driver who is currently assigned to any vehicle is rejected with HTTP 409 Conflict.

- **Method**: `DELETE`
- **Path**: `/api/drivers/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the driver to delete
- **Response**: `204 No Content`
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Driver with specified ID does not exist
  - `409 Conflict`: Cannot delete driver because the driver is currently assigned to a vehicle
