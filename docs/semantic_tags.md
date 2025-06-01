# Supported Semantic Tags

This document summarizes the supported semantic tags in the JSON Stream Faker project.

## String

### datetime

Generates a formatted datetime string.

**Constraints:**

*   `format`: (Optional) The format of the datetime string. Defaults to `yyyy-MM-dd'T'HH:mm:ss'Z'`.
*   `min`: (Optional) The minimum datetime string.
*   `max`: (Optional) The maximum datetime string.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "datetime",
  "constraints": {
    "format": "yyyy-MM-dd HH:mm:ss",
    "min": "2023-01-01 00:00:00",
    "max": "2023-12-31 23:59:59"
  }
}
```

### date

Generates a formatted date string (date only, no time).

**Constraints:**

*   `format`: (Optional) The format of the date string. Defaults to `yyyy-MM-dd`.
*   `min`: (Optional) The minimum date string.
*   `max`: (Optional) The maximum date string.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "date",
  "constraints": {
    "format": "MM/dd/yyyy",
    "min": "01/01/2023",
    "max": "12/31/2023"
  }
}
```

### time

Generates a formatted time string (time only, no date).

**Constraints:**

*   `format`: (Optional) The format of the time string. Defaults to `HH:mm:ss`.
*   `min`: (Optional) The minimum time string.
*   `max`: (Optional) The maximum time string.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "time",
  "constraints": {
    "format": "HH:mm",
    "min": "08:00",
    "max": "17:00"
  }
}
```

### timestamp

Generates a Unix timestamp (seconds since epoch).

**Constraints:**

*   `min`: (Optional) The minimum timestamp.
*   `max`: (Optional) The maximum timestamp.
*   `milliseconds`: (Optional) Whether to use milliseconds. Defaults to `false`.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "timestamp",
  "constraints": {
    "min": "1672531200",
    "max": "1704067200",
    "milliseconds": "true"
  }
}
```

### skewed\_id

Generates a skewed ID.

**Constraints:**

*   `distribution`: (Required) The distribution type. Supported values are `log-normal` and `pareto`.
*   `prefix`: (Optional) The prefix for the ID.
*   `logNormalScale`: (Optional) The scale parameter for the log-normal distribution.
*   `logNormalShape`: (Optional) The shape parameter for the log-normal distribution.
*   `paretoScale`: (Optional) The scale parameter for the Pareto distribution.
*   `paretoShape`: (Optional) The shape parameter for the Pareto distribution.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "skewed_id",
  "skewedIdConfig": {
    "distribution": "log-normal",
    "prefix": "ID-",
    "logNormalScale": 2.0,
    "logNormalShape": 0.5
  }
}
```

### name

Generates a full name.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "name"
}
```

### firstName

Generates a first name.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "firstName"
}
```

### lastName

Generates a last name.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "lastName"
}
```

### email

Generates an email address.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "email"
}
```

### phoneNumber

Generates a phone number.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "phoneNumber"
}
```

### address

Generates a full address.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "address"
}
```

### street

Generates a street address.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "street"
}
```

### city

Generates a city.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "city"
}
```

### state

Generates a state.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "state"
}
```

### zipCode

Generates a zip code.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "zipCode"
}
```

### country

Generates a country.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "country"
}
```

### company

Generates a company name.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "company"
}
```

### uuid

Generates a UUID.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "uuid"
}
```

### ipv4

Generates an IPv4 address.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "ipv4"
}
```

### ipv6

Generates an IPv6 address.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "ipv6"
}
```

### url

Generates a URL.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "url"
}
```

### isbn

Generates an ISBN.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "isbn"
}
```

### creditCard

Generates a credit card number.

**Example:**

```json
{
  "type": "string",
  "semanticTag": "creditCard"
}
```

## Integer

### age

Generates an age between 1 and 100.

**Example:**

```json
{
  "type": "integer",
  "semanticTag": "age"
}
```

### year

Generates a year between 1900 and 2023.

**Example:**

```json
{
  "type": "integer",
  "semanticTag": "year"
}
```

### month

Generates a month between 1 and 12.

**Example:**

```json
{
  "type": "integer",
  "semanticTag": "month"
}
```

### day

Generates a day between 1 and 31.

**Example:**

```json
{
  "type": "integer",
  "semanticTag": "day"
}
```

### price

Generates a random number with 5 digits.

**Example:**

```json
{
  "type": "integer",
  "semanticTag": "price"
}
```

## Number

### latitude

Generates a latitude.

**Example:**

```json
{
  "type": "number",
  "semanticTag": "latitude"
}
```

### longitude

Generates a longitude.

**Example:**

```json
{
  "type": "number",
  "semanticTag": "longitude"
}
```

### percentage

Generates a percentage between 0 and 100.

**Example:**

```json
{
  "type": "number",
  "semanticTag": "percentage"
}