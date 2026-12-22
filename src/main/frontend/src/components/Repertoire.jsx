import React, { useState, useEffect } from 'react';
import { movieService, screeningService } from '../services/api';

const Repertoire = ({ onSelectScreening }) => {
    const [movies, setMovies] = useState([]);
    const [allScreenings, setAllScreenings] = useState([]);
    const [selectedDate, setSelectedDate] = useState(new Date().toISOString().split('T')[0]);
    const [error, setError] = useState(null);

    useEffect(() => {
        Promise.all([movieService.getAll(), screeningService.getAll()])
            .then(([moviesRes, screeningsRes]) => {
                setMovies(moviesRes.data);
                setAllScreenings(screeningsRes.data);
            })
            .catch(err => {
                console.error("Failed to fetch data", err);
                setError("Could not connect to the server. Make sure the backend is running on port 8080.");
            });
    }, []);

    // Get unique dates from all screenings for the date picker (optional, or just use a standard picker)
    const availableDates = [...new Set(allScreenings.map(s => s.startTime.split('T')[0]))].sort();

    // Filter screenings by selected date
    const filteredScreenings = allScreenings.filter(s => s.startTime.startsWith(selectedDate));

    // Group filtered screenings by movie
    const screeningsByMovie = filteredScreenings.reduce((acc, s) => {
        acc[s.movie.id] = acc[s.movie.id] || [];
        acc[s.movie.id].push(s);
        return acc;
    }, {});

    // Sort screenings within each movie by time
    Object.keys(screeningsByMovie).forEach(movieId => {
        screeningsByMovie[movieId].sort((a, b) => new Date(a.startTime) - new Date(b.startTime));
    });

    if (error) return <div className="error-message">{error}</div>;
    if (movies.length === 0) return <div className="loading-message">Loading movies...</div>;

    return (
        <div className="repertoire-container">
            <h1>Cinema Repertoire</h1>
            
            <div className="date-selector">
                <label htmlFor="repertoire-date">Select Date: </label>
                <input 
                    type="date" 
                    id="repertoire-date"
                    value={selectedDate} 
                    onChange={(e) => setSelectedDate(e.target.value)} 
                />
                <div className="quick-dates">
                    {availableDates.slice(0, 5).map(date => (
                        <button 
                            key={date} 
                            className={`date-chip ${selectedDate === date ? 'active' : ''}`}
                            onClick={() => setSelectedDate(date)}
                        >
                            {new Date(date).toLocaleDateString([], { weekday: 'short', day: 'numeric', month: 'numeric', year: 'numeric' })}
                        </button>
                    ))}
                </div>
            </div>

            <div className="movie-grid">
                {movies
                    .filter(movie => screeningsByMovie[movie.id]) // Only show movies that have screenings on selected date
                    .map(movie => (
                        <div key={movie.id} className="movie-card">
                            <div className="movie-info-section">
                                <h2>{movie.title}</h2>
                                <p className="movie-meta"><strong>Genre:</strong> {movie.genre} | <strong>Duration:</strong> {movie.duration} min</p>
                                <p className="movie-desc">{movie.description}</p>
                            </div>
                            
                            <div className="screenings-section">
                                <h3>Available Screenings:</h3>
                                <div className="screenings-container">
                                    {screeningsByMovie[movie.id].map(screening => (
                                        <button 
                                            key={screening.id}
                                            className="screening-btn"
                                            onClick={() => onSelectScreening(screening)}
                                        >
                                            <span className="time">{new Date(screening.startTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
                                            <span className="price">{screening.price} PLN</span>
                                        </button>
                                    ))}
                                </div>
                            </div>
                        </div>
                    ))}
                {Object.keys(screeningsByMovie).length === 0 && (
                    <div className="no-screenings-alert">
                        No screenings scheduled for {new Date(selectedDate).toLocaleDateString()}.
                    </div>
                )}
            </div>
        </div>
    );
};

export default Repertoire;
