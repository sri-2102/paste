import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';

function ViewPaste() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [paste, setPaste] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const API_BASE_URL = process.env.REACT_APP_API_URL || '';

  useEffect(() => {
    let isMounted = true;
    
    const fetchPaste = async () => {
      try {
        const response = await fetch(`${API_BASE_URL}/api/pastes/${id}`);
        const data = await response.json();

        if (!isMounted) return;

        if (!response.ok) {
          setError(data.error || 'Paste not found or expired');
          setLoading(false);
          return;
        }

        setPaste(data);
        setLoading(false);
      } catch (err) {
        if (!isMounted) return;
        setError('Network error. Please make sure the backend server is running.');
        setLoading(false);
      }
    };

    fetchPaste();
    
    return () => {
      isMounted = false;
    };
  }, [id]);

  const formatExpiry = (expiresAt) => {
    if (!expiresAt) return null;
    
    const now = Date.now();
    const remainingMs = expiresAt - now;
    
    if (remainingMs <= 0) return 'Expired';
    
    const seconds = Math.floor(remainingMs / 1000);
    const minutes = Math.floor(seconds / 60);
    const hours = Math.floor(minutes / 60);
    const days = Math.floor(hours / 24);
    
    if (days > 0) return `${days} day${days > 1 ? 's' : ''}`;
    if (hours > 0) return `${hours} hour${hours > 1 ? 's' : ''}`;
    if (minutes > 0) return `${minutes} minute${minutes > 1 ? 's' : ''}`;
    return `${seconds} second${seconds > 1 ? 's' : ''}`;
  };

  if (loading) {
    return (
      <div className="container">
        <div className="loading">Loading paste...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="container">
        <div className="alert alert-error">
          {error}
        </div>
        <button className="btn btn-primary" onClick={() => navigate('/')}>
          Create New Paste
        </button>
      </div>
    );
  }

  return (
    <div className="container">
      <h2>Paste</h2>
      
      <div className="paste-content">
        {paste.content}
      </div>

      <div className="paste-info">
        {paste.remaining_views !== null && (
          <p><strong>Remaining Views:</strong> {paste.remaining_views}</p>
        )}
        {paste.expires_at !== null && (
          <p><strong>Expires In:</strong> {formatExpiry(paste.expires_at)}</p>
        )}
        {paste.remaining_views === null && paste.expires_at === null && (
          <p><strong>Status:</strong> No expiration</p>
        )}
      </div>

      <button className="btn btn-primary" onClick={() => navigate('/')}>
        Create New Paste
      </button>
    </div>
  );
}

export default ViewPaste;
