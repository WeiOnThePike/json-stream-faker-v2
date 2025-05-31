import React from 'react';
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom';
import './App.css';
import SchemaList from './components/SchemaList';
import SchemaDetail from './components/SchemaDetail';
import SchemaUpload from './components/SchemaUpload';

function App() {
  return (
    <Router>
      <div className="App">
        <header className="App-header">
          <h1>JSON Stream Faker Admin</h1>
          <nav>
            <Link to="/">Schemas</Link>
            <Link to="/upload">Upload Schema</Link>
          </nav>
        </header>
        <main>
          <Routes>
            <Route path="/" element={<SchemaList />} />
            <Route path="/schema/:id" element={<SchemaDetail />} />
            <Route path="/upload" element={
              <SchemaUpload onUploadSuccess={() => {
                // Navigate back to schema list after 1.5s delay to show success message
                setTimeout(() => window.location.href = '/', 1500);
              }} />
            } />
          </Routes>
        </main>
        <footer>
          <p>JSON Stream Faker Admin UI - Version 1.0</p>
        </footer>
      </div>
    </Router>
  );
}

export default App;