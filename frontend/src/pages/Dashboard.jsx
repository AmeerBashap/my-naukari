import React, { useState, useEffect } from 'react';
import { checkNaukriInstalled, openNaukriApp, checkAppInstalled, launchApp } from '../services/nativeBridge';
import { Capacitor } from '@capacitor/core';
import './Dashboard.css';

const Dashboard = () => {
  const [naukriInstalled, setNaukriInstalled] = useState(null);
  const [testApps, setTestApps] = useState([
    { name: 'YouTube', pkg: 'com.google.android.youtube', installed: null, icon: '📺' },
    { name: 'Amazon', pkg: 'in.amazon.mShop.android.shopping', installed: null, icon: '🛒' },
    { name: 'Rapido', pkg: 'com.rapido.passenger', installed: null, icon: '🛵' },
  ]);
  const [isMobile, setIsMobile] = useState(Capacitor.isNativePlatform());
  const [debugLogs, setDebugLogs] = useState([]);
  
  // Job Automation Criteria Profile
  const [isEditingProfile, setIsEditingProfile] = useState(false);
  const [profile, setProfile] = useState(() => {
    const saved = localStorage.getItem('agentic_profile');
    return saved ? JSON.parse(saved) : {
      jobTitle: '',
      location: '',
      techStack: '',
      experience: '',
      resumeOverview: '',
      geminiApiKey: import.meta.env.VITE_GEMINI_API_KEY || ''
    };
  });

  const saveProfile = () => {
    localStorage.setItem('agentic_profile', JSON.stringify(profile));
    setIsEditingProfile(false);
    addLog('Profile saved locally.');
  };

  const handleProfileChange = (field, value) => {
    setProfile(prev => ({ ...prev, [field]: value }));
  };

  const addLog = (msg) => {
    setDebugLogs(prev => [`[${new Date().toLocaleTimeString()}] ${msg}`, ...prev].slice(0, 10));
  };

  const updateAppStatus = (pkg, installed) => {
    setTestApps(prev => prev.map(app => app.pkg === pkg ? { ...app, installed } : app));
  };

  useEffect(() => {
    addLog(`System initialized. Platform: ${Capacitor.getPlatform()}`);
    if (isMobile) {
      const checkAll = async () => {
        // Check Naukri
        addLog('Checking Naukri...');
        const naukri = await checkNaukriInstalled();
        if (naukri.success) {
          setNaukriInstalled(naukri.installed);
          addLog(`Naukri: ${naukri.installed ? 'FOUND' : 'NOT FOUND'}`);
        }

        // Check Test Apps
        for (const app of testApps) {
          addLog(`Checking ${app.name}...`);
          const res = await checkAppInstalled(app.pkg);
          if (res.success) {
            updateAppStatus(app.pkg, res.installed);
            addLog(`${app.name}: ${res.installed ? 'FOUND' : 'NOT FOUND'}`);
          }
        }
      };
      checkAll();
    }
  }, [isMobile]);

  const handleOpenNaukri = async () => {
    addLog('Starting Automation Service...');
    
    // Call the native bridge to start automation
    const { startAutomation } = await import('../services/nativeBridge');
    await startAutomation({
      jobTitle: profile.jobTitle,
      location: profile.location,
      techStack: profile.techStack,
      experience: profile.experience,
      resumeOverview: profile.resumeOverview,
      geminiApiKey: profile.geminiApiKey
    });

    addLog('Opening Naukri...');
    const result = await openNaukriApp();
    if (!result.success) addLog(`Failed: ${result.error}`);
  };

  const handleTestApp = async (app) => {
    addLog(`Launching ${app.name}...`);
    const result = await launchApp(app.pkg);
    if (!result.success) addLog(`Failed: ${result.error}`);
  };

  return (
    <div className="dashboard-container">
      <div className="mobile-header">
        <h2>Mobile Command Center</h2>
        <p className="app-version">v1.1.0-TESTING</p>
      </div>

      <div className="status-grid">
        <div className="status-tile main-tile">
          <span className="tile-label">Naukri Status</span>
          <span className={`tile-value ${naukriInstalled === null ? 'checking' : (naukriInstalled ? 'yes' : 'no')}`}>
            {naukriInstalled === null ? '...' : (naukriInstalled ? 'Installed' : 'Missing')}
          </span>
        </div>
      </div>

      <div className="action-center">
        <div className="automation-config">
          <div className="config-header">
            <h3>My Automation Profile</h3>
            <button className="edit-btn" onClick={() => isEditingProfile ? saveProfile() : setIsEditingProfile(true)}>
              {isEditingProfile ? 'Save Profile' : 'Edit Profile'}
            </button>
          </div>
          {isEditingProfile ? (
            <div className="profile-inputs">
              <input type="text" placeholder="Target Job Title (e.g. Frontend Developer)" 
                value={profile.jobTitle} onChange={(e) => handleProfileChange('jobTitle', e.target.value)} />
              <input type="text" placeholder="Location (e.g. Remote, Bangalore)" 
                value={profile.location} onChange={(e) => handleProfileChange('location', e.target.value)} />
              <input type="text" placeholder="Tech Stack (comma separated)" 
                value={profile.techStack} onChange={(e) => handleProfileChange('techStack', e.target.value)} />
              <input type="number" placeholder="Years of Experience" 
                value={profile.experience} onChange={(e) => handleProfileChange('experience', e.target.value)} />
              <textarea placeholder="Brief Resume Overview / Skills Summary" rows="3"
                value={profile.resumeOverview} onChange={(e) => handleProfileChange('resumeOverview', e.target.value)} />
              <input type="password" placeholder="Gemini API Key (AIzaSy...)" 
                value={profile.geminiApiKey || ''} onChange={(e) => handleProfileChange('geminiApiKey', e.target.value)} />
            </div>
          ) : (
            <div className="profile-view">
              <p><strong>Role:</strong> {profile.jobTitle || 'Not set'}</p>
              <p><strong>Location:</strong> {profile.location || 'Not set'}</p>
              <p><strong>Tech Stack:</strong> {profile.techStack || 'Not set'}</p>
              <p><strong>Experience:</strong> {profile.experience ? `${profile.experience} years` : 'Not set'}</p>
              {profile.resumeOverview && <p><strong>Overview:</strong> {profile.resumeOverview}</p>}
              <p><strong>Gemini API Key:</strong> {profile.geminiApiKey ? '••••••••' + profile.geminiApiKey.slice(-4) : 'Not set'}</p>
            </div>
          )}
        </div>
        <button className="naukri-btn primary" onClick={handleOpenNaukri}>
          <span className="btn-icon">🚀</span> Launch & Automate
        </button>
      </div>

      <div className="test-center">
        <h3>Bridge Test Center</h3>
        <div className="test-grid">
          {testApps.map(app => (
            <div key={app.pkg} className="test-card">
              <div className="test-info">
                <span className="test-icon">{app.icon}</span>
                <span className="test-name">{app.name}</span>
                <span className={`test-badge ${app.installed === null ? '' : (app.installed ? 'found' : 'missing')}`}>
                  {app.installed === null ? '?' : (app.installed ? 'Found' : 'No')}
                </span>
              </div>
              <button 
                className="test-btn" 
                onClick={() => handleTestApp(app)}
                disabled={!isMobile}
              >
                Launch
              </button>
            </div>
          ))}
        </div>
      </div>

      <div className="debug-section">
        <h3>Console Logs</h3>
        <div className="log-container">
          {debugLogs.map((log, i) => (
            <div key={i} className="log-entry">{log}</div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
