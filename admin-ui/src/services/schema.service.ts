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
  },
  
  /**
   * Subscribe to real-time schema updates using Server-Sent Events
   * @param callback Function to call when updates are received
   * @returns Object with a close method to unsubscribe from the event stream
   */
  subscribeToSchemaUpdates: (callback: (schemas: Schema[]) => void) => {
    let reconnectAttempts = 0;
    const maxReconnectAttempts = 5;
    const reconnectDelay = 2000; // Base delay in ms
    
    // Function to create the event source
    const createEventSource = () => {
      // Create a new SSE connection
      const eventSource = new EventSource(`${API_URL}/stream-updates`);
      
      // Listen for schema updates
      eventSource.addEventListener('schema-updates', (event) => {
        try {
          const schemas = JSON.parse(event.data as string) as Schema[];
          // Reset reconnect attempts on successful data
          reconnectAttempts = 0;
          callback(schemas);
        } catch (e) {
          console.error('Error parsing SSE data:', e);
        }
      });
      
      // Handle successful connection
      eventSource.onopen = () => {
        console.log('SSE connection established');
        reconnectAttempts = 0; // Reset on successful connection
      };
      
      // Handle errors with exponential backoff
      eventSource.onerror = (error) => {
        eventSource.close();
        
        if (reconnectAttempts < maxReconnectAttempts) {
          reconnectAttempts++;
          // Exponential backoff with jitter
          const delay = reconnectDelay * Math.pow(2, reconnectAttempts - 1) * (0.8 + Math.random() * 0.4);
          console.warn(`SSE connection error. Reconnecting in ${Math.round(delay / 1000)} seconds... (Attempt ${reconnectAttempts}/${maxReconnectAttempts})`);
          
          setTimeout(() => {
            try {
              createEventSource();
            } catch (e) {
              console.error('Error recreating event source:', e);
            }
          }, delay);
        } else {
          console.error('Maximum SSE reconnect attempts reached.');
        }
      };
      
      return eventSource;
    };
    
    // Create initial event source
    const eventSource = createEventSource();
    
    // Return object with close method to unsubscribe
    return {
      close: () => {
        eventSource.close();
      }
    };
  }
};