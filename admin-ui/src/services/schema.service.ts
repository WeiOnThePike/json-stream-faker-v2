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
   * Enhanced with better connection management, heartbeat detection, and fallback
   * @param callback Function to call when updates are received
   * @returns Object with a close method to unsubscribe from the event stream
   */
  subscribeToSchemaUpdates: (callback: (schemas: Schema[]) => void) => {
    let reconnectAttempts = 0;
    const maxReconnectAttempts = 30; // Even more generous maximum attempts
    const baseReconnectDelay = 1000; // 1 second base reconnect delay
    let eventSource: EventSource | null = null;
    let isManualClose = false;
    let heartbeatTimer: number | null = null;
    let connectionMonitor: number | null = null; // Additional monitor for connection state
    let lastMessageTime = Date.now();
    let isUsingFallback = false;
    let fallbackInterval: number | null = null;
    
    // Function to detect and handle stalled connections
    const setupConnectionMonitor = () => {
      if (connectionMonitor) {
        clearInterval(connectionMonitor);
      }
      
      // Check connection health every 10 seconds
      connectionMonitor = window.setInterval(() => {
        const now = Date.now();
        const timeSinceLastMessage = now - lastMessageTime;
        
        // If no message for 45 seconds, connection might be stalled even if browser thinks it's open
        if (timeSinceLastMessage > 45000) {
          console.warn(`SSE connection may be stalled - no messages for ${Math.round(timeSinceLastMessage/1000)}s`);
          
          // Force reconnection
          if (eventSource && eventSource.readyState !== EventSource.CLOSED) {
            console.warn('Forcing SSE reconnection for stalled connection');
            reconnect();
          }
        }
      }, 10000);
    };

    // Function to create the event source with error handling
    const createEventSource = () => {
      console.log("Creating new SSE connection...");
      
      try {
        // Close existing connection if any
        if (eventSource) {
          eventSource.close();
          eventSource = null;
        }
        
        // Clear any existing timers
        if (heartbeatTimer) {
          clearTimeout(heartbeatTimer);
          heartbeatTimer = null;
        }
        
        if (connectionMonitor) {
          clearInterval(connectionMonitor);
          connectionMonitor = null;
        }
        
        // Turn off fallback polling if active
        if (fallbackInterval) {
          clearInterval(fallbackInterval);
          fallbackInterval = null;
          isUsingFallback = false;
        }

        // Create a new EventSource with a cache buster and keepalive hint
        const timestamp = new Date().getTime();
        const defaultSseUrl = 'http://localhost:8085/api/schemas/stream-updates';
        const sseUrl = process.env.REACT_APP_SSE_URL || defaultSseUrl;
        eventSource = new EventSource(`${sseUrl}?_=${timestamp}&keepalive=true`);
        lastMessageTime = Date.now(); // Reset last message time
        
        // Start monitoring connection health immediately
        setupConnectionMonitor();
        
        // Set up a heartbeat check with longer timeout
        heartbeatTimer = window.setTimeout(() => {
          console.warn('SSE heartbeat timeout after 20s. Reconnecting...');
          reconnect();
        }, 20000); // 20 second initial timeout
        
        // Listen for schema updates
        eventSource.addEventListener('schema-updates', (event) => {
          try {
            // Reset heartbeat timer on each message
            if (heartbeatTimer) clearTimeout(heartbeatTimer);
            
            const schemas = JSON.parse(event.data as string) as Schema[];
            // Reset reconnect attempts on successful data
            reconnectAttempts = 0;
            lastMessageTime = Date.now(); // Update last message timestamp
            callback(schemas);
            
            // Set up a new heartbeat timer with more tolerance
            heartbeatTimer = window.setTimeout(() => {
              console.warn('SSE message timeout. Reconnecting...');
              reconnect();
            }, 30000); // 30 second timeout between data messages
          } catch (e) {
            console.error('Error parsing SSE data:', e);
          }
        });
        
        // Handle successful connection
        eventSource.onopen = () => {
          console.log('SSE connection established successfully');
          reconnectAttempts = 0; // Reset on successful connection
          
          // Fetch data immediately on connection to avoid waiting for first event
          SchemaService.getAllSchemas()
            .then(schemas => callback(schemas))
            .catch(err => console.error('Error fetching initial schemas:', err));
        };
        
        // Handle errors with improved logging
        eventSource.onerror = (error) => {
          console.warn('SSE connection error occurred');
          
          // Don't attempt to reconnect if manually closed
          if (isManualClose) {
            return;
          }
          
          // Clean up heartbeat timer
          if (heartbeatTimer) {
            clearTimeout(heartbeatTimer);
            heartbeatTimer = null;
          }
          
          reconnect();
        };
      } catch (e) {
        console.error('Error creating EventSource:', e);
        reconnect();
      }
      
      return eventSource;
    };
    
    // Function to handle reconnection logic
    const reconnect = () => {
      try {
        // Close the existing connection
        if (eventSource) {
          eventSource.close();
          eventSource = null;
        }
        
        if (heartbeatTimer) {
          clearTimeout(heartbeatTimer);
          heartbeatTimer = null;
        }
        
        if (reconnectAttempts < maxReconnectAttempts && !isManualClose) {
          reconnectAttempts++;
          // Linear backoff with small jitter for more predictable reconnection
          const delay = Math.min(baseReconnectDelay * reconnectAttempts, 5000) * (0.9 + Math.random() * 0.2);
          console.warn(`SSE connection closed. Reconnecting in ${Math.round(delay / 1000)} seconds... (Attempt ${reconnectAttempts}/${maxReconnectAttempts})`);
          
          setTimeout(() => {
            if (!isManualClose) {
              createEventSource();
            }
          }, delay);
        } else if (!isManualClose) {
          console.error('Maximum SSE reconnect attempts reached. Falling back to polling...');
          // Use polling as fallback when SSE fails repeatedly
          pollForUpdates();
        }
      } catch (e) {
        console.error('Error during reconnection:', e);
      }
    };
    
    // Function to periodically poll for updates as a fallback
    const pollForUpdates = () => {
      if (isManualClose) return;
      
      console.log("Using REST API fallback to fetch schemas");
      SchemaService.getAllSchemas()
        .then(schemas => {
          callback(schemas);
          setTimeout(pollForUpdates, 2000); // Poll every 2 seconds as fallback
        })
        .catch(err => {
          console.error('Error in fallback polling:', err);
          setTimeout(pollForUpdates, 5000); // Retry after 5 seconds on error
        });
    };
    
    // Create initial event source
    eventSource = createEventSource();
    
    // Return object with close method to unsubscribe
    return {
      close: () => {
        console.log('Manually closing SSE connection');
        isManualClose = true;
        
        if (heartbeatTimer) {
          clearTimeout(heartbeatTimer);
          heartbeatTimer = null;
        }
        
        if (eventSource) {
          eventSource.close();
          eventSource = null;
        }
      }
    };
  }
};
