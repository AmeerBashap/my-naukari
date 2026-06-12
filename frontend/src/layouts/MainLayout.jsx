import React from 'react';
import Navigation from '../components/Navigation';
import './MainLayout.css';

const MainLayout = ({ children }) => {
  return (
    <div className="main-layout">
      <header className="app-header">
        <h1>Agentic Job Apply AI</h1>
        <Navigation />
      </header>
      <main className="content">
        {children}
      </main>
      <footer className="app-footer">
        <p>&copy; 2026 Agentic Job Apply AI. All rights reserved.</p>
      </footer>
    </div>
  );
};

export default MainLayout;
