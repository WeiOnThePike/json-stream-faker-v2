import React, { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Schema } from '../types/schema';
import { SchemaService } from '../services/schema.service';
import './SchemaList.css';

const SchemaList: React.FC = () => {
  const [schemas, setSchemas] = useState<Schema[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [updatedCounts, setUpdatedCounts] = useState<Record<string, boolean>>({});
  const sseSubscriptionRef = useRef<{ close: () => void } | null>(null);
  const previousCountsRef = useRef<Record<string, number>>({});
  const navigate = useNavigate();

  // Load schemas on component mount and subscribe to real-time updates
  useEffect(() => {
    // Initial fetch of schemas (this will populate the list while SSE connection establishes)
    fetchSchemas();

    let reconnectTimer: NodeJS.Timeout | null = null;
    
    // Function to setup SSE subscription with reconnection handling
    const setupSubscription = () => {
      console.log('Setting up SSE subscription for SchemaList');
      
      // Subscribe to real-time updates
      const subscription = SchemaService.subscribeToSchemaUpdates((updatedSchemas) => {
        // Track which schemas have updated message counts
        const updatedMessageCounts: Record<string, boolean> = {};
        
        updatedSchemas.forEach(schema => {
          const prevCount = previousCountsRef.current[schema.id] || 0;
          if (prevCount !== schema.messageCount && prevCount !== 0) {
            updatedMessageCounts[schema.id] = true;
          }
          // Update the previous counts for next comparison
          previousCountsRef.current[schema.id] = schema.messageCount;
        });
        
        setSchemas(updatedSchemas);
        
        // Set the updated counts to show animation
        if (Object.keys(updatedMessageCounts).length > 0) {
          setUpdatedCounts(updatedMessageCounts);
          
          // Clear the animation classes after animation completes
          setTimeout(() => {
            setUpdatedCounts({});
          }, 800); // Match this to the animation duration
        }
      });

      // Store the subscription reference for cleanup
      sseSubscriptionRef.current = subscription;
    };
    
    // Setup the initial subscription
    setupSubscription();

    // Cleanup subscription when component unmounts
    return () => {
      if (sseSubscriptionRef.current) {
        console.log('Closing SSE subscription for SchemaList');
        sseSubscriptionRef.current.close();
      }
      
      if (reconnectTimer) {
        clearTimeout(reconnectTimer);
      }
    };
  }, []);

  // Fetch all schemas from the API
  const fetchSchemas = async () => {
    try {
      setLoading(true);
      const data = await SchemaService.getAllSchemas();
      setSchemas(data);
      setError(null);
    } catch (err) {
      setError('Failed to load schemas. Please try again later.');
      console.error('Error fetching schemas:', err);
    } finally {
      setLoading(false);
    }
  };

  // Toggle schema active state (pause/resume)
  const toggleSchemaState = async (id: string, isPaused: boolean) => {
    try {
      if (isPaused) {
        await SchemaService.startGenerator(id);
      } else {
        await SchemaService.pauseGenerator(id);
      }
      // No need to manually refresh since we have real-time updates now
    } catch (err) {
      setError(`Failed to ${isPaused ? 'resume' : 'pause'} schema. Please try again.`);
      console.error('Error toggling schema state:', err);
    }
  };

  // Delete a schema
  const deleteSchema = async (id: string) => {
    if (window.confirm('Are you sure you want to delete this schema? This action cannot be undone.')) {
      try {
        await SchemaService.deleteSchema(id);
        // No need to manually refresh since we have real-time updates now
      } catch (err) {
        setError('Failed to delete schema. Please try again.');
        console.error('Error deleting schema:', err);
      }
    }
  };

  // Render schema status with appropriate styling
  const renderStatus = (schema: Schema) => {
    if (!schema.active) {
      return <span className="status inactive">Inactive</span>;
    } else if (schema.paused) {
      return <span className="status paused">Paused</span>;
    } else {
      return <span className="status active">Active</span>;
    }
  };

  return (
    <div className="schema-list-container">
      <div className="header-with-button">
        <h2>Schemas</h2>
        <button 
          onClick={() => navigate('/upload')} 
          className="upload-btn"
        >
          Upload Schema
        </button>
      </div>
      
      {error && <div className="error-message">{error}</div>}
      
      {loading ? (
        <div className="loading">Loading schemas...</div>
      ) : schemas.length === 0 ? (
        <div className="no-schemas">
          <p>No schemas found. Add a new schema to get started.</p>
        </div>
      ) : (
        <table className="schema-table">
          <thead>
            <tr>
              <th>Name</th>
              <th>Kafka Topic</th>
              <th>Status</th>
              <th>Message Count</th>
              <th>Batch Size</th>
              <th>Interval (ms)</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {schemas.map(schema => (
              <tr key={schema.id}>
                <td>
                  <Link to={`/schema/${schema.id}`}>{schema.schemaName}</Link>
                </td>
                <td>{schema.kafkaTopic}</td>
                <td>{renderStatus(schema)}</td>
                <td className={updatedCounts[schema.id] ? 'message-count-updated' : ''}>
                  {schema.messageCount.toLocaleString()}
                </td>
                <td>{schema.batchSize}</td>
                <td>{schema.intervalMs}</td>
                <td className="actions">
                  <button
                    onClick={() => toggleSchemaState(schema.id, schema.paused)}
                    disabled={!schema.active}
                    className={schema.paused ? 'resume-btn' : 'pause-btn'}
                  >
                    {schema.paused ? 'Resume' : 'Pause'}
                  </button>
                  <button
                    onClick={() => deleteSchema(schema.id)}
                    className="delete-btn"
                  >
                    Delete
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
};

export default SchemaList;