import React, { useState, useEffect } from 'react';
import { checkHealth } from '../services/api';

const Home = () => {
  const [healthStatus, setHealthStatus] = useState('Checking...');

  useEffect(() => {
    const getHealth = async () => {
      try {
        const data = await checkHealth();
        setHealthStatus(data.status);
      } catch (error) {
        setHealthStatus('Backend Offline');
      }
    };
    getHealth();
  }, []);

  return (
    <div className="page-container">
      <h2>Welcome to Agentic Job Apply AI</h2>
      <p>Your AI-powered assistant for automating job applications.</p>
      
      <div className="status-card">
        <h3>Backend Status</h3>
        <p className={`status ${healthStatus.toLowerCase()}`}>
          {healthStatus}
        </p>
      </div>

      <div className="features-grid">
        <div className="feature-item">
          <h4>Smart Automation</h4>
          <p>Automate repetitive application tasks with AI.</p>
        </div>
        <div className="feature-item">
          <h4>Multi-Platform</h4>
          <p>Works on Naukri and other popular platforms.</p>
        </div>
        <div className="feature-item">
          <h4>Mobile Ready</h4>
          <p>Take your job search anywhere with our mobile app.</p>
        </div>
      </div>
    </div>
  );
};

export default Home;
