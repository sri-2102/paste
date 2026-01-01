import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';

function CreatePaste() {
  const [content, setContent] = useState('');
  const [ttlSeconds, setTtlSeconds] = useState('');
  const [maxViews, setMaxViews] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [createdPaste, setCreatedPaste] = useState(null);
  const navigate = useNavigate();

  const API_BASE_URL = process.env.REACT_APP_API_URL || '';

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const requestBody = {
        content: content
      };

      if (ttlSeconds && parseInt(ttlSeconds) > 0) {
        requestBody.ttl_seconds = parseInt(ttlSeconds);
      }

      if (maxViews && parseInt(maxViews) > 0) {
        requestBody.max_views = parseInt(maxViews);
      }

      const response = await fetch(`${API_BASE_URL}/api/pastes`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(requestBody),
      });

      const data = await response.json();

      if (!response.ok) {
        setError(data.error || 'Failed to create paste');
        setLoading(false);
        return;
      }

      setCreatedPaste(data);
      setLoading(false);
    } catch (err) {
      setError('Network error. Please make sure the backend server is running.');
      setLoading(false);
    }
  };

  const handleReset = () => {
    setContent('');
    setTtlSeconds('');
    setMaxViews('');
    setError('');
    setCreatedPaste(null);
  };

  const viewPaste = () => {
    navigate(`/paste/${createdPaste.id}`);
  };

  if (createdPaste) {
    const fullUrl = `${window.location.origin}/paste/${createdPaste.id}`;
    
    return (
      <div className="container">
        <div className="success-container">
          <h2>✓ Paste Created Successfully!</h2>
          <div className="url-display">
            <p><strong>Shareable URL:</strong></p>
            <a href={fullUrl} target="_blank" rel="noopener noreferrer">
              {fullUrl}
            </a>
          </div>
          <button className="btn btn-primary" onClick={viewPaste}>
            View Paste
          </button>
          <button className="btn btn-secondary" onClick={handleReset}>
            Create Another Paste
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="container">
      <h2>Create New Paste</h2>
      
      {error && (
        <div className="alert alert-error">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label htmlFor="content">Content *</label>
          <textarea
            id="content"
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder="Enter your text here..."
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="ttl">Time to Live (seconds)</label>
          <input
            id="ttl"
            type="number"
            min="1"
            value={ttlSeconds}
            onChange={(e) => setTtlSeconds(e.target.value)}
            placeholder="Optional"
          />
          <small>Leave empty for no expiration</small>
        </div>

        <div className="form-group">
          <label htmlFor="maxViews">Maximum Views</label>
          <input
            id="maxViews"
            type="number"
            min="1"
            value={maxViews}
            onChange={(e) => setMaxViews(e.target.value)}
            placeholder="Optional"
          />
          <small>Leave empty for unlimited views</small>
        </div>

        <button 
          type="submit" 
          className="btn btn-primary" 
          disabled={loading || !content.trim()}
        >
          {loading ? 'Creating...' : 'Create Paste'}
        </button>
      </form>
    </div>
  );
}

export default CreatePaste;
