package com.github.smartnose.jsonstreamfaker.sdk.util;

/**
 * Utility class providing common schema templates for quick setup
 */
public class SchemaTemplates {

    /**
     * A simple user profile schema with basic fields
     */
    public static final String USER_PROFILE_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "userId": {
              "type": "string",
              "faker": "uuid"
            },
            "firstName": {
              "type": "string",
              "faker": "name.firstName"
            },
            "lastName": {
              "type": "string",
              "faker": "name.lastName"
            },
            "email": {
              "type": "string",
              "faker": "internet.emailAddress"
            },
            "age": {
              "type": "integer",
              "minimum": 18,
              "maximum": 80
            },
            "country": {
              "type": "string",
              "faker": "address.country"
            }
          },
          "required": ["userId", "firstName", "lastName", "email", "age"]
        }
        """;

    /**
     * E-commerce order schema
     */
    public static final String ECOMMERCE_ORDER_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "orderId": {
              "type": "string",
              "faker": "uuid"
            },
            "customerId": {
              "type": "string",
              "faker": "uuid"
            },
            "orderDate": {
              "type": "string",
              "format": "date-time",
              "faker": "date.recent"
            },
            "items": {
              "type": "array",
              "minItems": 1,
              "maxItems": 5,
              "items": {
                "type": "object",
                "properties": {
                  "productId": {
                    "type": "string",
                    "faker": "uuid"
                  },
                  "productName": {
                    "type": "string",
                    "faker": "commerce.productName"
                  },
                  "quantity": {
                    "type": "integer",
                    "minimum": 1,
                    "maximum": 10
                  },
                  "price": {
                    "type": "number",
                    "minimum": 5.00,
                    "maximum": 500.00
                  }
                },
                "required": ["productId", "productName", "quantity", "price"]
              }
            },
            "totalAmount": {
              "type": "number",
              "minimum": 10.00,
              "maximum": 2000.00
            },
            "currency": {
              "type": "string",
              "enum": ["USD", "EUR", "GBP", "CAD", "AUD"]
            },
            "status": {
              "type": "string",
              "enum": ["pending", "confirmed", "shipped", "delivered", "cancelled"]
            }
          },
          "required": ["orderId", "customerId", "orderDate", "items", "totalAmount", "currency", "status"]
        }
        """;

    /**
     * IoT sensor data schema
     */
    public static final String IOT_SENSOR_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "sensorId": {
              "type": "string",
              "faker": "uuid"
            },
            "deviceType": {
              "type": "string",
              "enum": ["temperature", "humidity", "pressure", "light", "motion", "air_quality"]
            },
            "location": {
              "type": "object",
              "properties": {
                "building": {
                  "type": "string",
                  "faker": "address.buildingNumber"
                },
                "floor": {
                  "type": "integer",
                  "minimum": 1,
                  "maximum": 50
                },
                "room": {
                  "type": "string",
                  "faker": "random.alphaNumeric(4)"
                },
                "coordinates": {
                  "type": "object",
                  "properties": {
                    "latitude": {
                      "type": "number",
                      "minimum": -90,
                      "maximum": 90
                    },
                    "longitude": {
                      "type": "number",
                      "minimum": -180,
                      "maximum": 180
                    }
                  }
                }
              },
              "required": ["building", "floor", "room"]
            },
            "reading": {
              "type": "number",
              "minimum": -50,
              "maximum": 150
            },
            "unit": {
              "type": "string",
              "enum": ["celsius", "fahrenheit", "percent", "pascal", "lux", "ppm"]
            },
            "batteryLevel": {
              "type": "integer",
              "minimum": 0,
              "maximum": 100
            },
            "signalStrength": {
              "type": "integer",
              "minimum": -100,
              "maximum": 0
            }
          },
          "required": ["sensorId", "deviceType", "location", "reading", "unit", "batteryLevel"]
        }
        """;

    /**
     * Web analytics event schema
     */
    public static final String WEB_ANALYTICS_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "sessionId": {
              "type": "string",
              "faker": "uuid"
            },
            "userId": {
              "type": "string",
              "faker": "uuid"
            },
            "eventType": {
              "type": "string",
              "enum": ["page_view", "click", "scroll", "form_submit", "download", "search", "purchase"]
            },
            "page": {
              "type": "object",
              "properties": {
                "url": {
                  "type": "string",
                  "faker": "internet.url"
                },
                "title": {
                  "type": "string",
                  "faker": "lorem.sentence"
                },
                "referrer": {
                  "type": "string",
                  "faker": "internet.url"
                }
              },
              "required": ["url", "title"]
            },
            "userAgent": {
              "type": "string",
              "faker": "internet.userAgent"
            },
            "ipAddress": {
              "type": "string",
              "faker": "internet.ipV4Address"
            },
            "browser": {
              "type": "object",
              "properties": {
                "name": {
                  "type": "string",
                  "enum": ["Chrome", "Firefox", "Safari", "Edge", "Opera"]
                },
                "version": {
                  "type": "string",
                  "faker": "random.alphaNumeric(10)"
                }
              }
            },
            "device": {
              "type": "object",
              "properties": {
                "type": {
                  "type": "string",
                  "enum": ["desktop", "tablet", "mobile"]
                },
                "os": {
                  "type": "string",
                  "enum": ["Windows", "macOS", "Linux", "iOS", "Android"]
                }
              }
            },
            "duration": {
              "type": "integer",
              "minimum": 100,
              "maximum": 300000
            }
          },
          "required": ["sessionId", "eventType", "page", "userAgent", "ipAddress"]
        }
        """;

    /**
     * Financial transaction schema
     */
    public static final String FINANCIAL_TRANSACTION_SCHEMA = """
        {
          "type": "object",
          "properties": {
            "transactionId": {
              "type": "string",
              "faker": "uuid"
            },
            "accountId": {
              "type": "string",
              "faker": "finance.account"
            },
            "type": {
              "type": "string",
              "enum": ["credit", "debit", "transfer", "fee", "interest"]
            },
            "amount": {
              "type": "number",
              "minimum": 0.01,
              "maximum": 10000.00
            },
            "currency": {
              "type": "string",
              "enum": ["USD", "EUR", "GBP", "JPY", "CAD", "AUD", "CHF"]
            },
            "description": {
              "type": "string",
              "faker": "finance.transactionDescription"
            },
            "merchant": {
              "type": "object",
              "properties": {
                "name": {
                  "type": "string",
                  "faker": "company.name"
                },
                "category": {
                  "type": "string",
                  "enum": ["grocery", "restaurant", "gas_station", "retail", "online", "entertainment", "travel", "healthcare"]
                },
                "location": {
                  "type": "string",
                  "faker": "address.city"
                }
              }
            },
            "authorizationCode": {
              "type": "string",
              "faker": "random.alphaNumeric(8)"
            },
            "processingFee": {
              "type": "number",
              "minimum": 0,
              "maximum": 50.00
            }
          },
          "required": ["transactionId", "accountId", "type", "amount", "currency", "description"]
        }
        """;

    private SchemaTemplates() {
        // Utility class - prevent instantiation
    }
}
