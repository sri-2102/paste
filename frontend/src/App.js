import React from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import CreatePaste from './components/CreatePaste';
import ViewPaste from './components/ViewPaste';
import './App.css';

function App() {
  return (
    <Router>
      <div className="App">
        <header className="App-header">
          <h1>Pastebin</h1>
        </header>
        <main className="App-main">
          <Routes>
            <Route path="/" element={<CreatePaste />} />
            <Route path="/paste/:id" element={<ViewPaste />} />
          </Routes>
        </main>
      </div>
    </Router>
  );
}

export default App;
