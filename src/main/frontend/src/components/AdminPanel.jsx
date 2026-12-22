import React, { useState, useEffect } from 'react';
import { movieService, screeningService, bookingService } from '../services/api';

const AdminPanel = () => {
    const [activeTab, setActiveTab] = useState('movies');
    const [movies, setMovies] = useState([]);
    const [screenings, setScreenings] = useState([]);
    const [bookings, setBookings] = useState([]);
    
    // Form states
    const [movieForm, setMovieForm] = useState({ title: '', description: '', duration: '', genre: '' });
    const [screeningForm, setScreeningForm] = useState({ movieId: '', startTime: '', price: '' });
    const [editingMovieId, setEditingMovieId] = useState(null);

    useEffect(() => {
        loadData();
    }, [activeTab]);

    const loadData = () => {
        if (activeTab === 'movies') movieService.getAll().then(res => setMovies(res.data));
        if (activeTab === 'screenings') {
            screeningService.getAll().then(res => setScreenings(res.data));
            movieService.getAll().then(res => setMovies(res.data));
        }
        if (activeTab === 'bookings') bookingService.getAll().then(res => setBookings(res.data));
    };

    const handleMovieSubmit = (e) => {
        e.preventDefault();
        if (editingMovieId) {
            movieService.update(editingMovieId, movieForm).then(() => {
                alert("Movie updated!");
                setMovieForm({ title: '', description: '', duration: '', genre: '' });
                setEditingMovieId(null);
                loadData();
            }).catch(err => alert("Error updating movie: " + (err.response?.data?.message || err.message)));
        } else {
            movieService.create(movieForm).then(() => {
                alert("Movie added!");
                setMovieForm({ title: '', description: '', duration: '', genre: '' });
                loadData();
            }).catch(err => alert("Error adding movie: " + (err.response?.data?.message || err.message)));
        }
    };

    const handleStartEditMovie = (movie) => {
        setEditingMovieId(movie.id);
        setMovieForm({
            title: movie.title,
            description: movie.description,
            duration: movie.duration,
            genre: movie.genre
        });
    };

    const handleCancelEditMovie = () => {
        setEditingMovieId(null);
        setMovieForm({ title: '', description: '', duration: '', genre: '' });
    };

    const handleDeleteMovie = (id) => {
        if (window.confirm("Delete this movie? All associated screenings and bookings will also be deleted. Proceed?")) {
            movieService.delete(id)
                .then(() => loadData())
                .catch(err => alert("Error deleting movie: " + (err.response?.data?.message || err.message)));
        }
    };

    const handleAddScreening = (e) => {
        e.preventDefault();
        const screeningData = {
            movie: { id: screeningForm.movieId },
            startTime: screeningForm.startTime,
            price: screeningForm.price
        };
        screeningService.create(screeningData).then(() => {
            alert("Screening added!");
            setScreeningForm({ movieId: '', startTime: '', price: '' });
            loadData();
        }).catch(err => alert("Error adding screening: " + err.message));
    };

    const handleDeleteScreening = (id) => {
        if (window.confirm("Delete this screening? All associated bookings will also be deleted. Proceed?")) {
            screeningService.delete(id)
                .then(() => loadData())
                .catch(err => alert("Error deleting screening: " + (err.response?.data?.message || err.message)));
        }
    };

    return (
        <div className="admin-panel">
            <h2>Admin Panel</h2>
            <div className="admin-tabs">
                <button className={activeTab === 'movies' ? 'active' : ''} onClick={() => setActiveTab('movies')}>Movies</button>
                <button className={activeTab === 'screenings' ? 'active' : ''} onClick={() => setActiveTab('screenings')}>Screenings</button>
                <button className={activeTab === 'bookings' ? 'active' : ''} onClick={() => setActiveTab('bookings')}>All Bookings</button>
            </div>

            <div className="admin-content">
                {activeTab === 'movies' && (
                    <section>
                        <h3>{editingMovieId ? "Edit Movie" : "Manage Movies"}</h3>
                        <form onSubmit={handleMovieSubmit} className="admin-form">
                            <input placeholder="Title" value={movieForm.title} onChange={e => setMovieForm({...movieForm, title: e.target.value})} required />
                            <input placeholder="Description" value={movieForm.description} onChange={e => setMovieForm({...movieForm, description: e.target.value})} required />
                            <input type="number" placeholder="Duration (min)" value={movieForm.duration} onChange={e => setMovieForm({...movieForm, duration: e.target.value})} required />
                            <input placeholder="Genre" value={movieForm.genre} onChange={e => setMovieForm({...movieForm, genre: e.target.value})} required />
                            <div className="form-actions" style={{ display: 'flex', gap: '8px' }}>
                                <button type="submit">{editingMovieId ? "Update Movie" : "Add Movie"}</button>
                                {editingMovieId && <button type="button" onClick={handleCancelEditMovie} className="cancel-btn">Cancel</button>}
                            </div>
                        </form>
                        <table>
                            <thead>
                                <tr><th>ID</th><th>Title</th><th>Genre</th><th>Actions</th></tr>
                            </thead>
                            <tbody>
                                {movies.map(m => (
                                    <tr key={m.id}>
                                        <td>{m.id}</td>
                                        <td>{m.title}</td>
                                        <td>{m.genre}</td>
                                        <td>
                                            <button onClick={() => handleStartEditMovie(m)} style={{ marginRight: '8px' }}>Edit</button>
                                            <button onClick={() => handleDeleteMovie(m.id)}>Delete</button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </section>
                )}

                {activeTab === 'screenings' && (
                    <section>
                        <h3>Manage Screenings</h3>
                        <form onSubmit={handleAddScreening} className="admin-form">
                            <select value={screeningForm.movieId} onChange={e => setScreeningForm({...screeningForm, movieId: e.target.value})} required>
                                <option value="">Select Movie</option>
                                {movies.map(m => <option key={m.id} value={m.id}>{m.title}</option>)}
                            </select>
                            <input type="datetime-local" value={screeningForm.startTime} onChange={e => setScreeningForm({...screeningForm, startTime: e.target.value})} required />
                            <input type="number" step="0.01" placeholder="Price" value={screeningForm.price} onChange={e => setScreeningForm({...screeningForm, price: e.target.value})} required />
                            <button type="submit">Add Screening</button>
                        </form>
                        <table>
                            <thead>
                                <tr><th>ID</th><th>Movie</th><th>Time</th><th>Price</th><th>Actions</th></tr>
                            </thead>
                            <tbody>
                                {screenings.map(s => (
                                    <tr key={s.id}>
                                        <td>{s.id}</td>
                                        <td>{s.movie.title}</td>
                                        <td>{new Date(s.startTime).toLocaleString()}</td>
                                        <td>{s.price} PLN</td>
                                        <td><button onClick={() => handleDeleteScreening(s.id)}>Delete</button></td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </section>
                )}

                {activeTab === 'bookings' && (
                    <section>
                        <h3>All System Bookings</h3>
                        <table>
                            <thead>
                                <tr><th>ID</th><th>User</th><th>Movie</th><th>Time</th><th>Seats</th></tr>
                            </thead>
                            <tbody>
                                {bookings.map(b => (
                                    <tr key={b.id}>
                                        <td>{b.id}</td>
                                        <td>{b.user.username}</td>
                                        <td>{b.screening.movie.title}</td>
                                        <td>{new Date(b.screening.startTime).toLocaleString()}</td>
                                        <td>{b.seats.length}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </section>
                )}
            </div>
        </div>
    );
};

export default AdminPanel;
