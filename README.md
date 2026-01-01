# Pastebin-like Web Application

A minimal Pastebin-like web application built with React.js frontend and Spring Boot backend. Users can create text pastes with optional expiration constraints (time-to-live and/or maximum view count) and share them via URLs.

## Features

- Create text pastes with arbitrary content
- Optional constraints:
  - Time-to-live (TTL) in seconds
  - Maximum view count
- Shareable URLs for each paste
- View pastes via web UI or direct HTML endpoint
- Automatic paste expiration when constraints are met
- Safe HTML rendering (XSS prevention)
- Comprehensive automated test coverage

## Technology Stack

**Backend:**
- Java 17
- Spring Boot 3.2.1
- Spring Data JPA
- H2 Database (file-based for persistence)
- Maven

**Frontend:**
- React 18.2
- React Router 6.20
- JavaScript (ES6+)

## Persistence Layer

The application uses **H2 Database** in file-based mode for persistence. The database file is stored at `./data/pastebin` relative to where the backend is run. This ensures data survives across application restarts.

**Why H2?**
- Zero configuration required
- File-based persistence (data survives restarts)
- Suitable for development and small-scale production
- Can easily be replaced with PostgreSQL/MySQL for larger deployments

**Database Schema:**
- Table: `pastes`
- Fields: `id` (UUID), `content` (TEXT), `created_at` (BIGINT), `expires_at` (BIGINT), `max_views` (INT), `view_count` (INT)

## API Endpoints

### Health Check
```
GET /api/healthz
```
Returns service health status.

**Response (200):**
```json
{
  "ok": true
}
```

### Create Paste
```
POST /api/pastes
Content-Type: application/json
```

**Request Body:**
```json
{
  "content": "Your text here",
  "ttl_seconds": 3600,    // Optional: seconds until expiration
  "max_views": 10         // Optional: maximum number of views
}
```

**Response (201):**
```json
{
  "id": "generated-uuid",
  "url": "/p/generated-uuid"
}
```

**Error Response (400):**
```json
{
  "error": "Error message"
}
```

### Get Paste (API)
```
GET /api/pastes/:id
```

**Response (200):**
```json
{
  "content": "Paste content",
  "remaining_views": 5,        // null if unlimited
  "expires_at": 1735599600000  // null if no TTL
}
```

**Error Response (404):**
```json
{
  "error": "Paste not found or expired"
}
```

### View Paste (HTML)
```
GET /p/:id
```

Returns HTML page with paste content. Returns 404 if paste doesn't exist or has expired.

## Local Setup and Installation

### Prerequisites

- **Java 17** or higher ([Download](https://adoptium.net/))
- **Node.js 16+** and npm ([Download](https://nodejs.org/))
- **Maven 3.6+** ([Download](https://maven.apache.org/download.cgi))

### Backend Setup

1. Navigate to the backend directory:
```bash
cd backend
```

2. Install dependencies and run tests:
```bash
mvn clean install
```

3. Run the Spring Boot application:
```bash
mvn spring-boot:run
```

The backend server will start on `http://localhost:8080`

**Alternative: Run with JAR**
```bash
mvn clean package
java -jar target/pastebin-backend-1.0.0.jar
```

### Frontend Setup

1. Navigate to the frontend directory:
```bash
cd frontend
```

2. Install dependencies:
```bash
npm install
```

3. Start the development server:
```bash
npm start
```

The frontend will start on `http://localhost:3000` and automatically proxy API requests to the backend.

### Access the Application

Open your browser and go to:
```
http://localhost:3000
```

## Running Tests

### Backend Tests

Run all automated tests:
```bash
cd backend
mvn test
```

The test suite includes:
- Health check endpoint validation
- Paste creation and retrieval
- View limit enforcement
- TTL enforcement
- Combined constraints
- Input validation
- Error handling
- Concurrent access handling
- XSS prevention

### Test Coverage

✓ Health check returns correct status and JSON  
✓ All API responses have correct Content-Type  
✓ Paste creation and retrieval work as specified  
✓ View limits are enforced correctly  
✓ TTL constraints are enforced  
✓ Combined constraints trigger correctly  
✓ Invalid inputs return 4xx with JSON  
✓ Unavailable pastes return 404  
✓ No negative remaining view counts under concurrent load  
✓ HTML endpoint safely escapes content (XSS prevention)

## Test Mode

For deterministic testing, the application supports a test mode:

1. Set environment variable:
```bash
export TEST_MODE=1
```

2. Include `x-test-now-ms` header in requests:
```bash
curl -H "x-test-now-ms: 1735599600000" http://localhost:8080/api/pastes/abc123
```

This allows you to control time for testing TTL functionality.

## Configuration

Backend configuration is in `backend/src/main/resources/application.properties`:

```properties
# Server port
server.port=8080

# Database location
spring.datasource.url=jdbc:h2:file:./data/pastebin

# Test mode (0=disabled, 1=enabled)
test.mode=${TEST_MODE:0}
```

## Project Structure

```
.
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/pastebin/
│   │   │   │   ├── PastebinApplication.java
│   │   │   │   ├── controller/
│   │   │   │   │   └── PasteController.java
│   │   │   │   ├── dto/
│   │   │   │   │   ├── CreatePasteRequest.java
│   │   │   │   │   ├── CreatePasteResponse.java
│   │   │   │   │   ├── PasteResponse.java
│   │   │   │   │   ├── ErrorResponse.java
│   │   │   │   │   └── HealthResponse.java
│   │   │   │   ├── entity/
│   │   │   │   │   └── Paste.java
│   │   │   │   ├── repository/
│   │   │   │   │   └── PasteRepository.java
│   │   │   │   └── service/
│   │   │   │       └── PasteService.java
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/
│   │       └── java/com/pastebin/
│   │           └── PastebinApplicationTests.java
│   └── pom.xml
│
├── frontend/
│   ├── public/
│   │   └── index.html
│   ├── src/
│   │   ├── components/
│   │   │   ├── CreatePaste.js
│   │   │   └── ViewPaste.js
│   │   ├── App.js
│   │   ├── App.css
│   │   ├── index.js
│   │   └── index.css
│   └── package.json
│
└── README.md
```

## Design Decisions

### Backend Architecture

1. **Layered Architecture**: Controller → Service → Repository pattern for clean separation of concerns
2. **JPA/Hibernate**: ORM for database abstraction and easy migration to other databases
3. **Transaction Management**: `@Transactional` ensures atomic view count increments
4. **UUID Primary Keys**: Secure, non-sequential identifiers for pastes
5. **Time Handling**: Millisecond timestamps for precise expiration logic

### Concurrency Safety

- View count increments are performed within transactions
- Expiration checks happen before and after incrementing to prevent serving expired content
- Database-level consistency ensures no race conditions

### Security

- HTML content escaping prevents XSS attacks
- CORS enabled for frontend-backend communication
- No hardcoded credentials (H2 uses default empty password)

### Scalability Considerations

- Stateless backend design (no global mutable state)
- H2 can be replaced with PostgreSQL/MySQL for production
- Horizontal scaling possible with shared database
- View counts use optimistic concurrency control

## Production Deployment

For production deployment:

1. **Replace H2 with PostgreSQL/MySQL**:
   - Update `application.properties` with production database URL
   - Add appropriate JDBC driver dependency

2. **Build Production Frontend**:
   ```bash
   cd frontend
   npm run build
   ```

3. **Configure API URL**:
   - Set `REACT_APP_API_URL` environment variable for frontend
   - Or serve frontend and backend from same domain

4. **Environment Variables**:
   - Set database credentials via environment variables
   - Never commit sensitive data to version control

5. **Deploy Options**:
   - Docker containers
   - Cloud platforms (Heroku, AWS, Azure, GCP)
   - Traditional VPS

## License

This project is for educational purposes.

## Development Time

Estimated development time: 2-4 hours (as per requirements)
