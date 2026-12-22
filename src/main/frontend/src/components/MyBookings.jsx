import React, { useState, useEffect } from 'react';
import { bookingService } from '../services/api';

const MyBookings = ({ userId }) => {
    const [bookings, setBookings] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        if (userId) {
            loadBookings();
        }
    }, [userId]);

    const loadBookings = () => {
        setLoading(true);
        bookingService.getUserBookings(userId)
            .then(res => {
                setBookings(res.data);
                setLoading(false);
            })
            .catch(err => {
                console.error("Error loading bookings:", err);
                setLoading(false);
            });
    };

    const handleCancel = (bookingId) => {
        if (window.confirm("Are you sure you want to cancel this booking?")) {
            bookingService.delete(bookingId)
                .then(() => {
                    alert("Booking cancelled successfully.");
                    loadBookings();
                })
                .catch(err => alert("Error cancelling booking: " + err.message));
        }
    };

    if (loading) return <div>Loading your bookings...</div>;

    return (
        <div className="my-bookings-container">
            <h2>My Bookings</h2>
            {bookings.length === 0 ? (
                <p>You have no active bookings.</p>
            ) : (
                <div className="bookings-list">
                    {bookings.map(booking => (
                        <div key={booking.id} className="booking-card">
                            <div className="booking-info">
                                <h3>{booking.screening.movie.title}</h3>
                                <p><strong>Date:</strong> {new Date(booking.screening.startTime).toLocaleString()}</p>
                                <p><strong>Seats:</strong> {booking.seats.map(s => `Row ${s.rowNumber} Seat ${s.seatNumber}`).join(', ')}</p>
                                <p><strong>Status:</strong> <span className={`status-${booking.status.toLowerCase()}`}>{booking.status}</span></p>
                            </div>
                            <div className="booking-actions">
                                <button 
                                    onClick={() => handleCancel(booking.id)}
                                    className="cancel-btn"
                                >
                                    Cancel Reservation
                                </button>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default MyBookings;
