import React from 'react';

const Settings = () => {
  return (
    <div className="page-container">
      <h2>Settings</h2>
      <form className="settings-form">
        <div className="form-group">
          <label>Target Platforms</label>
          <div className="checkbox-group">
            <label><input type="checkbox" checked disabled /> Naukri</label>
            <label><input type="checkbox" disabled /> LinkedIn</label>
            <label><input type="checkbox" disabled /> Indeed</label>
          </div>
        </div>
        <div className="form-group">
          <label>AI Automation Level</label>
          <select disabled>
            <option>Semi-Automatic</option>
            <option>Fully-Automatic</option>
          </select>
        </div>
        <button type="button" className="save-btn" disabled>Save Settings</button>
      </form>
    </div>
  );
};

export default Settings;
