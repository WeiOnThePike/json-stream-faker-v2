import React, { useState, useEffect } from 'react';
import { SchemaService } from '../services/schema.service';
import { AppConfig, Schema } from '../types/schema';
import './SchemaUpload.css';

const SchemaUpload: React.FC<{ onUploadSuccess: () => void }> = ({ onUploadSuccess }) => {
  // State for form fields
  const [schemaName, setSchemaName] = useState('');
  const [kafkaTopic, setKafkaTopic] = useState('');
  const [schemaContent, setSchemaContent] = useState('');
  const [batchSize, setBatchSize] = useState<number | null>(null);
  const [intervalMs, setIntervalMs] = useState<number | null>(null);
  const [autoStart, setAutoStart] = useState(true);
  const [addTimestamp, setAddTimestamp] = useState(true);
  const [timestampField, setTimestampField] = useState('timestamp');
  const [fileName, setFileName] = useState('');

  // State for UI
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [config, setConfig] = useState<AppConfig | null>(null);
  const [activeTopics, setActiveTopics] = useState<Set<string>>(new Set());
  const [schemas, setSchemas] = useState<Schema[]>([]);
  const [showPreview, setShowPreview] = useState(false);

  // Load application configuration and existing schemas on component mount
  useEffect(() => {
    const fetchData = async () => {
      try {
        // Fetch app configuration
        const appConfig = await SchemaService.getConfig();
        setConfig(appConfig);
        
        // Set default values from config
        setBatchSize(appConfig.defaults.batchSize);
        setIntervalMs(appConfig.defaults.intervalMs);

        // Fetch existing schemas to extract active topics
        const existingSchemas = await SchemaService.getAllSchemas();
        setSchemas(existingSchemas);
        
        // Extract unique topic names from schemas
        const topics = new Set<string>();
        existingSchemas.forEach(schema => {
          if (schema.kafkaTopic) {
            topics.add(schema.kafkaTopic);
          }
        });
        setActiveTopics(topics);
      } catch (err) {
        console.error('Error fetching initial data:', err);
        // Set some reasonable defaults if config cannot be fetched
        setBatchSize(100);
        setIntervalMs(1000);
      }
    };

    fetchData();
  }, []);

  // Handle file input change
  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    
    setFileName(file.name);
    
    // Extract schema name from file name (remove extension)
    const baseName = file.name.replace(/\.[^/.]+$/, '');
    setSchemaName(baseName);
    setKafkaTopic(baseName); // Use same name for topic by default
    
    // Read file contents
    const reader = new FileReader();
    reader.onload = (event) => {
      try {
        const content = event.target?.result as string;
        setSchemaContent(content);
        
        // Validate JSON
        JSON.parse(content);
      } catch (err) {
        setError('Invalid JSON schema file. Please check the file and try again.');
      }
    };
    reader.readAsText(file);
  };

  // Handle textarea input (direct JSON editing)
  const handleSchemaContentChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    setSchemaContent(e.target.value);
  };

  // Validate schema JSON
  const validateSchema = (schemaJson: string): boolean => {
    try {
      // First check if it's valid JSON
      const parsedSchema = JSON.parse(schemaJson);
      
      // Basic validation to ensure it's a JSON Schema format
      if (!parsedSchema.type && !parsedSchema.properties) {
        setError('Schema should contain at least "type" or "properties" field to be a valid JSON Schema.');
        return false;
      }
      
      return true;
    } catch (err: any) {
      setError(`Invalid JSON: ${err.message}`);
      return false;
    }
  };
  
  // Handle form submission
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setSuccess(null);

    try {
      // Validate JSON before sending
      if (!validateSchema(schemaContent)) {
        setLoading(false);
        return;
      }

      // Create schema
      const response = await SchemaService.createSchema({
        schemaName,
        kafkaTopic,
        schemaContent,
        batchSize: batchSize || undefined,
        intervalMs: intervalMs || undefined,
        autoStart,
        addGenerationTimestamp: addTimestamp,
        timestampFieldName: addTimestamp ? timestampField : undefined,
      });

      const successMessage = `
        Schema uploaded successfully! Stream ID: ${response.id}
        
        ${autoStart ? 'Data generation has started automatically.' : 'The schema has been uploaded but not started. You can start it from the schema list.'}
        
        The data is being sent to Kafka topic: ${kafkaTopic}
        
        You can view the stream in the Kafka UI at http://localhost:8080
      `;
      
      setSuccess(successMessage);
      
      // Add a view details button that appears after success
      const detailsButton = document.createElement('button');
      detailsButton.textContent = 'View Schema Details';
      detailsButton.classList.add('view-details-button');
      detailsButton.onclick = () => {
        window.location.href = `/schema/${response.id}`;
      };
      
      setTimeout(() => {
        const successElement = document.querySelector('.success-message');
        if (successElement && !successElement.querySelector('.view-details-button')) {
          successElement.appendChild(detailsButton);
        }
      }, 100);
      
      // Reset form
      setSchemaName('');
      setKafkaTopic('');
      setSchemaContent('');
      setFileName('');
      
      // Notify parent component
      onUploadSuccess();
    } catch (err: any) {
      setError(err.message || 'Failed to upload schema. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  // Sample schema templates
  const sampleTemplates = {
    person: `{
  "type": "object",
  "properties": {
    "id": {
      "type": "integer",
      "minimum": 1000,
      "maximum": 9999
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
      "faker": "internet.email"
    },
    "age": {
      "type": "integer",
      "minimum": 18,
      "maximum": 90
    }
  },
  "required": ["id", "firstName", "lastName", "email", "age"]
}`,
    sensor: `{
  "type": "object",
  "properties": {
    "sensorId": {
      "type": "string",
      "faker": "random.alphaNumeric"
    },
    "deviceType": {
      "type": "string",
      "enum": ["temperature", "humidity", "pressure", "motion", "light"]
    },
    "reading": {
      "type": "number",
      "minimum": 0,
      "maximum": 100
    },
    "batteryLevel": {
      "type": "number",
      "minimum": 0,
      "maximum": 100
    },
    "location": {
      "type": "object",
      "properties": {
        "lat": {
          "type": "number",
          "faker": "address.latitude"
        },
        "long": {
          "type": "number",
          "faker": "address.longitude"
        }
      }
    }
  }
}`
  };

  // Load a sample template
  const loadTemplate = (templateName: keyof typeof sampleTemplates) => {
    setSchemaContent(sampleTemplates[templateName]);
    setSchemaName(templateName + '-schema');
    setKafkaTopic(templateName + '-topic');
  };

  return (
    <div className="schema-upload-container">
      <h2>Upload Schema</h2>
      
      {error && <div className="error-message">{error}</div>}
      {success && <div className="success-message">{success}</div>}
      
      <form onSubmit={handleSubmit}>
        <div className="form-row">
          <div className="form-group half">
            <label htmlFor="schemaFile">Upload Schema File</label>
            <input
              type="file"
              id="schemaFile"
              accept=".json"
              onChange={handleFileChange}
            />
            {fileName && <div className="file-name">{fileName}</div>}
          </div>
          
          <div className="form-group half">
            <label>Or Use a Template</label>
            <div className="template-buttons">
              <button type="button" onClick={() => loadTemplate('person')}>Person Schema</button>
              <button type="button" onClick={() => loadTemplate('sensor')}>IoT Sensor Schema</button>
            </div>
          </div>
        </div>
        
        <div className="form-group">
          <label htmlFor="schemaName">Stream Name</label>
          <input
            type="text"
            id="schemaName"
            value={schemaName}
            onChange={(e) => setSchemaName(e.target.value)}
            required
          />
        </div>
        
        <div className="form-group">
          <label htmlFor="kafkaTopic">Kafka Topic</label>
          <div className="topic-input-container">
            <input
              type="text"
              id="kafkaTopic"
              value={kafkaTopic}
              onChange={(e) => setKafkaTopic(e.target.value)}
              required
            />
            {activeTopics.size > 0 && (
              <div className="topic-suggestion">
                <details>
                  <summary>View Existing Topics</summary>
                  <div className="topics-list">
                    {Array.from(activeTopics).map((topic) => (
                      <div 
                        key={topic} 
                        className="topic-item"
                        onClick={() => setKafkaTopic(topic)}
                      >
                        {topic}
                      </div>
                    ))}
                  </div>
                </details>
              </div>
            )}
          </div>
        </div>
        
        <div className="form-row">
          <div className="form-group half">
            <label htmlFor="batchSize">Batch Size</label>
            <input
              type="number"
              id="batchSize"
              value={batchSize === null ? '' : batchSize}
              onChange={(e) => setBatchSize(e.target.value ? parseInt(e.target.value) : null)}
              min="1"
            />
          </div>
          
          <div className="form-group half">
            <label htmlFor="intervalMs">Interval (ms)</label>
            <input
              type="number"
              id="intervalMs"
              value={intervalMs === null ? '' : intervalMs}
              onChange={(e) => setIntervalMs(e.target.value ? parseInt(e.target.value) : null)}
              min="10"
            />
          </div>
        </div>
        
        <div className="form-group">
          <label htmlFor="schemaContent">Schema JSON</label>
          <textarea
            id="schemaContent"
            value={schemaContent}
            onChange={handleSchemaContentChange}
            rows={10}
            required
          />
          {schemaContent && (
            <div className="schema-preview-toggle">
              <button 
                type="button" 
                onClick={() => {
                  // First validate the schema
                  if (validateSchema(schemaContent)) {
                    setShowPreview(!showPreview);
                  }
                }}
              >
                {showPreview ? 'Hide Preview' : 'Show Preview'}
              </button>
            </div>
          )}
          {showPreview && schemaContent && (
            <div className="schema-preview">
              <h4>Schema Preview</h4>
              <p>This is how the schema structure looks:</p>
              <pre>
                {(() => {
                  try {
                    const parsed = JSON.parse(schemaContent);
                    // Create a simplified preview
                    const preview: { properties: Record<string, any> } = { properties: {} };
                    if (parsed.properties) {
                      Object.keys(parsed.properties).forEach(key => {
                        const prop = parsed.properties[key];
                        preview.properties[key] = {
                          type: prop.type,
                          // Show faker function if available
                          ...(prop.faker && { faker: prop.faker }),
                          // Show enum values if available
                          ...(prop.enum && { enum: prop.enum })
                        };
                      });
                    }
                    return JSON.stringify(preview, null, 2);
                  } catch (e) {
                    return "Invalid JSON";
                  }
                })()}
              </pre>
            </div>
          )}
        </div>
        
        <div className="form-row checkbox-row">
          <div className="form-group">
            <label>
              <input
                type="checkbox"
                checked={autoStart}
                onChange={(e) => setAutoStart(e.target.checked)}
              />
              Auto Start
            </label>
          </div>
          
          <div className="form-group">
            <label>
              <input
                type="checkbox"
                checked={addTimestamp}
                onChange={(e) => setAddTimestamp(e.target.checked)}
              />
              Add Timestamp
            </label>
          </div>
        </div>
        
        {addTimestamp && (
          <div className="form-group">
            <label htmlFor="timestampField">Timestamp Field Name</label>
            <input
              type="text"
              id="timestampField"
              value={timestampField}
              onChange={(e) => setTimestampField(e.target.value)}
            />
          </div>
        )}
        
        <div className="form-group">
          <button type="submit" disabled={loading} className="primary">
            {loading ? 'Uploading...' : 'Upload Schema'}
          </button>
        </div>
      </form>
    </div>
  );
};

export default SchemaUpload;
