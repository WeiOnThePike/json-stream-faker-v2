import React from 'react';
import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom';
import './App.css';
import SchemaList from './components/SchemaList';
import SchemaDetail from './components/SchemaDetail';

function App() {
  return (
    <Router>
      <div className="App">
        <header className="App-header">
          <h1>JSON Stream Faker Admin</h1>
          <nav>
            <Link to="/">Schemas</Link>
          </nav>
        </header>
        <main>
          <Routes>
            <Route path="/" element={<SchemaList />} />
            <Route path="/schema/:id" element={<SchemaDetail />} />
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