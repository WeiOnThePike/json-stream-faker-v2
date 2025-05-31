import React, { useState, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { SchemaDetail as SchemaDetailType } from '../types/schema';
import { SchemaService } from '../services/schema.service';
import './SchemaDetail.css';

// Import react-json-view-lite and its styles
import { JsonView } from 'react-json-view-lite';
import 'react-json-view-lite/dist/index.css';
import './JsonViewerStyles.css'; // Custom styles for JSON viewer

const SchemaDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [schema, setSchema] = useState<SchemaDetailType | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [jsonContent, setJsonContent] = useState<any | null>(null);
  const [messageCountUpdated, setMessageCountUpdated] = useState<boolean>(false);
  const sseSubscriptionRef = useRef<{ close: () => void } | null>(null);
  const previousCountRef = useRef<number>(0);

  // Load schema details on component mount
  useEffect(() => {
    if (!id) {
      setError('Schema ID is missing');
      setLoading(false);
      return;
    }

    // Initial fetch of schema details (this will populate the UI while SSE connection establishes)
    fetchSchemaDetails(id);

    let reconnectTimer: NodeJS.Timeout | null = null;

    // Function to setup SSE subscription with reconnection handling
    const setupSubscription = () => {
      console.log('Setting up SSE subscription for SchemaDetail');
      
      // Subscribe to real-time updates
      const subscription = SchemaService.subscribeToSchemaUpdates((updatedSchemas) => {
        // Find the current schema in the updated list
        const updatedSchema = updatedSchemas.find(s => s.id === id);
        
        if (updatedSchema && schema) {
          // Check if the message count has changed
          const prevCount = previousCountRef.current;
          const newCount = updatedSchema.messageCount;
          
          if (prevCount !== newCount && prevCount !== 0) {
            // Trigger the animation
            setMessageCountUpdated(true);
            
            // Reset the animation after it completes
            setTimeout(() => {
              setMessageCountUpdated(false);
            }, 800); // Match this to the animation duration
          }
          
          // Update the previous count for next comparison
          previousCountRef.current = newCount;
          
          // Update only the real-time data like message count, status, etc.
          setSchema(prevSchema => {
            if (prevSchema) {
              return {
                ...prevSchema,
                active: updatedSchema.active,
                paused: updatedSchema.paused,
                messageCount: updatedSchema.messageCount,
                batchSize: updatedSchema.batchSize,
                intervalMs: updatedSchema.intervalMs
              };
            }
            return prevSchema;
          });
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
        console.log('Closing SSE subscription for SchemaDetail');
        sseSubscriptionRef.current.close();
      }
      
      if (reconnectTimer) {
        clearTimeout(reconnectTimer);
      }
    };
  }, [id]);

  // Parse JSON schema content when schema is loaded
  useEffect(() => {
    if (schema?.schemaContent) {
      try {
        const parsedContent = JSON.parse(schema.schemaContent);
        setJsonContent(parsedContent);
      } catch (err) {
        console.error('Error parsing schema JSON:', err);
        setError('Failed to parse schema JSON. The content may be invalid.');
      }
    }
  }, [schema?.schemaContent]);

  // Fetch schema details from the API
  const fetchSchemaDetails = async (schemaId: string) => {
    try {
      setLoading(true);
      const data = await SchemaService.getSchema(schemaId);
      setSchema(data);
      setError(null);
    } catch (err) {
      setError('Failed to load schema details. Please try again later.');
      console.error('Error fetching schema details:', err);
    } finally {
      setLoading(false);
    }
  };

  // Toggle schema active state (pause/resume)
  const toggleSchemaState = async () => {
    if (!schema || !id) return;
    
    try {
      if (schema.paused) {
        await SchemaService.startGenerator(id);
      } else {
        await SchemaService.pauseGenerator(id);
      }
      // No need to manually refresh since we have real-time updates now
    } catch (err) {
      setError(`Failed to ${schema.paused ? 'resume' : 'pause'} schema. Please try again.`);
      console.error('Error toggling schema state:', err);
    }
  };

  // Delete the schema and navigate back to the list
  const deleteSchema = async () => {
    if (!id) return;
    
    if (window.confirm('Are you sure you want to delete this schema? This action cannot be undone.')) {
      try {
        await SchemaService.deleteSchema(id);
        navigate('/'); // Navigate back to the schema list
      } catch (err) {
        setError('Failed to delete schema. Please try again.');
        console.error('Error deleting schema:', err);
      }
    }
  };

  // Render schema status with appropriate styling
  const renderStatus = () => {
    if (!schema) return null;
    
    if (!schema.active) {
      return <span className="status inactive">Inactive</span>;
    } else if (schema.paused) {
      return <span className="status paused">Paused</span>;
    } else {
      return <span className="status active">Active</span>;
    }
  };

  if (loading) {
    return <div className="schema-detail-container loading">Loading schema details...</div>;
  }

  if (error || !schema) {
    return (
      <div className="schema-detail-container">
        <div className="error-message">{error || 'Schema not found'}</div>
        <button onClick={() => navigate('/')} className="back-btn">Back to List</button>
      </div>
    );
  }

  return (
    <div className="schema-detail-container">
      <div className="header">
        <h2>{schema.schemaName}</h2>
        <div className="actions">
          <button onClick={() => navigate('/')} className="back-btn">
            Back to List
          </button>
          {schema.active && (
            <button
              onClick={toggleSchemaState}
              className={schema.paused ? 'resume-btn' : 'pause-btn'}
            >
              {schema.paused ? 'Resume' : 'Pause'}
            </button>
          )}
          <button onClick={deleteSchema} className="delete-btn">
            Delete
          </button>
        </div>
      </div>

      <div className="schema-info">
        <div className="details-section">
          <h3>Details</h3>
          <table className="details-table">
            <tbody>
              <tr>
                <th>ID:</th>
                <td>{schema.id}</td>
              </tr>
              <tr>
                <th>Name:</th>
                <td>{schema.schemaName}</td>
              </tr>
              <tr>
                <th>Kafka Topic:</th>
                <td>{schema.kafkaTopic}</td>
              </tr>
              <tr>
                <th>Status:</th>
                <td>{renderStatus()}</td>
              </tr>
              <tr>
                <th>Message Count:</th>
                <td className={messageCountUpdated ? 'message-count-updated' : ''}>
                  {schema.messageCount.toLocaleString()}
                </td>
              </tr>
              <tr>
                <th>Batch Size:</th>
                <td>{schema.batchSize}</td>
              </tr>
              <tr>
                <th>Interval (ms):</th>
                <td>{schema.intervalMs}</td>
              </tr>
              <tr>
                <th>Add Generation Timestamp:</th>
                <td>{schema.addGenerationTimestamp ? 'Yes' : 'No'}</td>
              </tr>
              {schema.addGenerationTimestamp && (
                <tr>
                  <th>Timestamp Field Name:</th>
                  <td>{schema.timestampFieldName}</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <div className="content-section">
          <h3>Schema Content</h3>
          <div className="json-viewer">
            {jsonContent ? (
              <JsonView data={jsonContent} />
            ) : (
              <div className="no-content">No valid JSON content to display</div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export default SchemaDetail;