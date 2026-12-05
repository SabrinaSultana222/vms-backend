# VMS REST API Documentation

Base URLs:
- `/api/vehicles`
- `/api/drivers`
- `/api/maintenance`
- `/api/documents`
- `/api/dashboard`

---

## Overview

The Vehicle Management System (VMS) provides REST endpoints for managing vehicle inventory, driver records, vehicle-driver assignments, vehicle maintenance history, and vehicle documents. Most requests and responses use JSON (`application/json`), except document uploads (`multipart/form-data`) and document downloads (binary file stream).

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

#### Document Type Enum
Vehicle documents use the `DocumentType` enum with five permitted values:
- `REGISTRATION`
- `TAX_TOKEN`
- `INSURANCE`
- `FITNESS_CERTIFICATE`
- `OTHER`

#### Document Expiry Status Enum
Document responses include a computed `expiryStatus` using the `ExpiryStatus` enum:
- `EXPIRED`: `expiryDate` is before today
- `EXPIRING_SOON`: `expiryDate` is today or within 30 days from today
- `VALID`: `expiryDate` is more than 30 days from today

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

---

## Maintenance Endpoints

### 1. Create Maintenance Record
Creates a new maintenance record for a specific vehicle.

- **Method**: `POST`
- **Path**: `/api/vehicles/{vehicleId}/maintenance`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `vehicleId` (Long, required): The unique identifier of the vehicle
- **Request Body**:
  ```json
  {
    "serviceDate": "2026-05-10",
    "type": "Oil Change",
    "cost": 150.00,
    "workshopVendor": "Metro Garage",
    "notes": "Synthetic 5W-30 oil and filter"
  }
  ```
  *Validation Rules*:
  - `serviceDate`: Required (ISO date `YYYY-MM-DD`)
  - `type`: Required (non-blank, max 100 chars)
  - `cost`: Required (decimal `>= 0`)
  - `workshopVendor`: Required (non-blank, max 150 chars)
  - `notes`: Optional (max 1000 chars)

- **Response**: `201 Created`
  ```json
  {
    "id": 10,
    "vehicleId": 1,
    "vehicleNumber": "DHK-11-2233",
    "serviceDate": "2026-05-10",
    "type": "Oil Change",
    "cost": 150.00,
    "workshopVendor": "Metro Garage",
    "notes": "Synthetic 5W-30 oil and filter"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure (missing required fields or negative `cost`)
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified `vehicleId` does not exist

---

### 2. List Vehicle Maintenance History (Paged)
Retrieves maintenance history for a vehicle, ordered by newest `serviceDate` first.

- **Method**: `GET`
- **Path**: `/api/vehicles/{vehicleId}/maintenance`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `vehicleId` (Long, required): The unique identifier of the vehicle
- **Query Parameters**:
  | Parameter | Type | Required | Default | Description |
  |---|---|---|---|---|
  | `page` | Integer | No | `0` | Zero-based page index. Must be `>= 0`. |
  | `size` | Integer | No | `10` | Page size. Must be between `1` and `100`. |

- **Response**: `200 OK`
  ```json
  {
    "content": [
      {
        "id": 10,
        "vehicleId": 1,
        "vehicleNumber": "DHK-11-2233",
        "serviceDate": "2026-05-10",
        "type": "Oil Change",
        "cost": 150.00,
        "workshopVendor": "Metro Garage",
        "notes": "Synthetic 5W-30 oil and filter"
      }
    ],
    "page": 0,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Invalid `page` or `size` query parameters
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified `vehicleId` does not exist

---

### 3. Update Maintenance Record
Updates an existing maintenance record by its ID.

- **Method**: `PUT`
- **Path**: `/api/maintenance/{id}`
- **Request Headers**:
  - `Content-Type: application/json`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the maintenance record
- **Request Body**: Same schema and validation rules as Create Maintenance Record.
- **Response**: `200 OK`
  ```json
  {
    "id": 10,
    "vehicleId": 1,
    "vehicleNumber": "DHK-11-2233",
    "serviceDate": "2026-05-10",
    "type": "Brake Service",
    "cost": 220.00,
    "workshopVendor": "Metro Garage",
    "notes": "Replaced front brake pads"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Validation failure
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Maintenance record with specified `id` does not exist

---

### 4. Delete Maintenance Record
Deletes a maintenance record by its ID.

- **Method**: `DELETE`
- **Path**: `/api/maintenance/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the maintenance record
- **Response**: `204 No Content`
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Maintenance record with specified `id` does not exist

---

## Vehicle Document Endpoints

### 1. Upload Vehicle Document
Uploads a document file for a vehicle using `multipart/form-data`. Files are stored on disk in the configured uploads directory (`vms.uploads.dir`, default `./uploads`) using a random generated filename.

- **Method**: `POST`
- **Path**: `/api/vehicles/{vehicleId}/documents`
- **Request Headers**:
  - `Content-Type: multipart/form-data`
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `vehicleId` (Long, required): The unique identifier of the vehicle
- **Form Data Fields**:
  - `documentType` (String/Enum, required): One of `REGISTRATION`, `TAX_TOKEN`, `INSURANCE`, `FITNESS_CERTIFICATE`, `OTHER`
  - `expiryDate` (Date, required): ISO date `YYYY-MM-DD`
  - `file` (File, required): Allowed formats: PDF (`application/pdf`), JPG (`image/jpeg`), PNG (`image/png`). Maximum size: `5MB`.

- **Response**: `201 Created`
  ```json
  {
    "id": 10,
    "vehicleId": 1,
    "vehicleNumber": "DHK-11-2233",
    "documentType": "INSURANCE",
    "expiryDate": "2027-05-01",
    "expiryStatus": "VALID",
    "originalFileName": "insurance.pdf",
    "contentType": "application/pdf",
    "fileSize": 102400,
    "uploadedAt": "2026-05-01T10:00:00Z"
  }
  ```
- **Common Errors**:
  - `400 Bad Request`: Missing fields, invalid `documentType` or `expiryDate`, unsupported file type (only PDF, JPG, PNG allowed), empty file, or file exceeds 5MB
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified `vehicleId` does not exist

---

### 2. List Vehicle Documents
Retrieves all documents for a vehicle with computed `expiryStatus`.

- **Method**: `GET`
- **Path**: `/api/vehicles/{vehicleId}/documents`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `vehicleId` (Long, required): The unique identifier of the vehicle
- **Response**: `200 OK`
  ```json
  [
    {
      "id": 10,
      "vehicleId": 1,
      "vehicleNumber": "DHK-11-2233",
      "documentType": "INSURANCE",
      "expiryDate": "2027-05-01",
      "expiryStatus": "VALID",
      "originalFileName": "insurance.pdf",
      "contentType": "application/pdf",
      "fileSize": 102400,
      "uploadedAt": "2026-05-01T10:00:00Z"
    }
  ]
  ```
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Vehicle with specified `vehicleId` does not exist

---

### 3. Download Vehicle Document
Downloads the stored document file. Requires JWT authentication.

- **Method**: `GET`
- **Path**: `/api/documents/{id}/download`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the document
- **Response**: `200 OK`
  - `Content-Type`: Stored document MIME type (`application/pdf`, `image/jpeg`, or `image/png`)
  - `Content-Disposition`: `attachment; filename="<originalFileName>"`
  - Body: Binary file content
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Document or file on disk does not exist

---

### 4. Delete Vehicle Document
Deletes a document record and removes its stored file from disk.

- **Method**: `DELETE`
- **Path**: `/api/documents/{id}`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Path Parameters**:
  - `id` (Long, required): The unique identifier of the document
- **Response**: `204 No Content`
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
  - `404 Not Found`: Document with specified `id` does not exist

---

## Dashboard Endpoints

### 1. Get Dashboard Summary
Retrieves aggregated fleet, driver, document expiry, and maintenance statistics using database count/sum queries.

- **Method**: `GET`
- **Path**: `/api/dashboard/summary`
- **Request Headers**:
  - `Authorization: Bearer <jwt-token>`
- **Response**: `200 OK`
  ```json
  {
    "totalVehicles": 12,
    "activeVehicles": 7,
    "inactiveVehicles": 2,
    "maintenanceVehicles": 3,
    "totalDrivers": 9,
    "expiredDocuments": 1,
    "expiringSoonDocuments": 3,
    "totalMaintenanceRecords": 20,
    "totalMaintenanceCost": 4321.50,
    "maintenanceCountLast30Days": 6
  }
  ```
  *Field Notes*:
  - `expiredDocuments`: Documents whose `expiryDate` is strictly before today.
  - `expiringSoonDocuments`: Documents whose `expiryDate` is between today and 30 days from today (inclusive).
  - `totalMaintenanceCost`: Sum of all maintenance record costs (`0` when there are no maintenance records).
  - `maintenanceCountLast30Days`: Maintenance records with `serviceDate` within the last 30 days (`today - 30 days` through `today`, inclusive).
- **Common Errors**:
  - `401 Unauthorized`: Missing or invalid JWT authentication token
