import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { SchemaDetail as SchemaDetailType } from '../types/schema';
import { SchemaService } from '../services/schema.service';
import './SchemaDetail.css';

// Import dynamic to handle the dynamic import of react-json-view
// eslint-disable-next-line @typescript-eslint/no-explicit-any
const ReactJson = React.lazy(() => import('react-json-view') as any);

const SchemaDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [schema, setSchema] = useState<SchemaDetailType | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [jsonContent, setJsonContent] = useState<any | null>(null);

  // Load schema details on component mount
  useEffect(() => {
    if (!id) {
      setError('Schema ID is missing');
      setLoading(false);
      return;
    }

    fetchSchemaDetails(id);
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
  }, [schema]);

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
      // Refresh the details
      fetchSchemaDetails(id);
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
    return <div className="loading">Loading schema details...</div>;
  }

  if (error) {
    return <div className="error-message">{error}</div>;
  }

  if (!schema) {
    return <div className="not-found">Schema not found</div>;
  }

  return (
    <div className="schema-detail-container">
      <div className="detail-header">
        <button className="back-button" onClick={() => navigate('/')}>
          Back to Schemas
        </button>
        <h2>{schema.schemaName}</h2>
      </div>
      
      <div className="schema-info">
        <div className="info-section">
          <h3>Schema Information</h3>
          <table className="info-table">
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
                <td>{schema.messageCount.toLocaleString()}</td>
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
        
        <div className="actions-section">
          <button 
            onClick={toggleSchemaState}
            disabled={!schema.active}
            className={schema.paused ? 'resume-btn' : 'pause-btn'}
          >
            {schema.paused ? 'Resume Generator' : 'Pause Generator'}
          </button>
          <button onClick={deleteSchema} className="delete-btn">
            Delete Schema
          </button>
        </div>
      </div>
      
      <div className="schema-content">
        <h3>Schema Content</h3>
        <div className="json-viewer">
          <React.Suspense fallback={<div>Loading JSON viewer...</div>}>
            {jsonContent && (
              <ReactJson
                src={jsonContent}
                theme="monokai"
                name={null}
                displayDataTypes={false}
                displayObjectSize={false}
                enableClipboard={false}
                collapsed={1}
              />
            )}
          </React.Suspense>
        </div>
      </div>
    </div>
  );
};

export default SchemaDetail;