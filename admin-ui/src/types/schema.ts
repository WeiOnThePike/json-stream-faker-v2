// TypeScript interfaces matching the Java DTOs

/**
 * Interface matching SchemaDto
 */
export interface Schema {
  id: string;
  schemaName: string;
  kafkaTopic: string;
  active: boolean;
  paused: boolean;
  messageCount: number;
  batchSize: number;
  intervalMs: number;
}

/**
 * Interface matching SchemaDetailDto
 */
export interface SchemaDetail extends Schema {
  schemaContent: string;
  addGenerationTimestamp: boolean;
  timestampFieldName: string;
}

/**
 * Interface matching CreateSchemaDto
 */
export interface CreateSchema {
  schemaName: string;
  kafkaTopic: string;
  schemaContent: string;
  batchSize?: number;
  intervalMs?: number;
  autoStart: boolean;
  addGenerationTimestamp: boolean;
  timestampFieldName?: string;
}

/**
 * Interface matching ApiResponseDto
 */
export interface ApiResponse {
  message: string;
  success: boolean;
}

/**
 * Interface for application configuration
 */
export interface AppConfig {
  kafka: {
    defaultBootstrapServers: string;
    autoCreateTopics: boolean;
  };
  defaults: {
    batchSize: number;
    intervalMs: number;
  };
}