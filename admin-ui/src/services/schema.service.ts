import axios from 'axios';
import { Schema, SchemaDetail, ApiResponse, CreateSchema } from '../types/schema';

// Base URL for API requests
const API_URL = '/api/schemas';

/**
 * Service to interact with the Schema API
 */
export const SchemaService = {
  /**
   * Get all schemas
   */
  getAllSchemas: async (): Promise<Schema[]> => {
    const response = await axios.get<Schema[]>(API_URL);
    return response.data;
  },

  /**
   * Get a specific schema by ID
   */
  getSchema: async (id: string): Promise<SchemaDetail> => {
    const response = await axios.get<SchemaDetail>(`${API_URL}/${id}`);
    return response.data;
  },

  /**
   * Create a new schema
   */
  createSchema: async (schema: CreateSchema): Promise<{ id: string; message: string }> => {
    const response = await axios.post(API_URL, schema);
    return response.data;
  },

  /**
   * Start a generator
   */
  startGenerator: async (id: string): Promise<ApiResponse> => {
    const response = await axios.post<ApiResponse>(`${API_URL}/${id}/start`);
    return response.data;
  },

  /**
   * Pause a generator
   */
  pauseGenerator: async (id: string): Promise<ApiResponse> => {
    const response = await axios.post<ApiResponse>(`${API_URL}/${id}/pause`);
    return response.data;
  },

  /**
   * Stop a generator
   */
  stopGenerator: async (id: string): Promise<ApiResponse> => {
    const response = await axios.post<ApiResponse>(`${API_URL}/${id}/stop`);
    return response.data;
  },

  /**
   * Delete a schema
   */
  deleteSchema: async (id: string): Promise<ApiResponse> => {
    const response = await axios.delete<ApiResponse>(`${API_URL}/${id}`);
    return response.data;
  },

  /**
   * Get application configuration
   */
  getConfig: async (): Promise<any> => {
    const response = await axios.get(`${API_URL}/config`);
    return response.data;
  }
};