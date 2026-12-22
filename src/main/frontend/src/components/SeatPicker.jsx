import React, { useState, useEffect } from 'react';
import { seatService, bookingService } from '../services/api';

const SeatPicker = ({ screening, userId, onBack }) => {
    const [allSeats, setAllSeats] = useState([]);
    const [bookedSeatIds, setBookedSeatIds] = useState([]);
    const [selectedSeats, setSelectedSeats] = useState([]);

    const loadBookedSeats = () => {
        bookingService.getBookedSeats(screening.id).then(res => {
            setBookedSeatIds(res.data);
        });
    };

    const socketRef = React.useRef(null);

    useEffect(() => {
        let isComponentMounted = true;

        const loadInitialData = async () => {
            try {
                const [seatsRes, bookedRes] = await Promise.all([
                    seatService.getAll(),
                    bookingService.getBookedSeats(screening.id)
                ]);
                
                if (isComponentMounted) {
                    setAllSeats(seatsRes.data);
                    setBookedSeatIds(bookedRes.data);
                    
                    // Delay WebSocket connection slightly to avoid double-mount issues
                    setTimeout(() => {
                        if (isComponentMounted) connect();
                    }, 50);
                }
            } catch (error) {
                console.error("Failed to load initial data", error);
            }
        };

        const connect = () => {
            if (!isComponentMounted) return;
            
            const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
            const wsUrl = `${protocol}//${window.location.host}/cinema-websocket`;
            
            socketRef.current = new WebSocket(wsUrl);

            socketRef.current.onopen = () => {
                if (isComponentMounted) console.log('Native WebSocket Connected');
            };
            
            socketRef.current.onmessage = (event) => {
                if (!isComponentMounted) return;
                console.log('WS Message:', event.data);
                if (event.data === `UPDATE_SEATS:${screening.id}`) {
                    loadBookedSeats();
                }
            };

            socketRef.current.onerror = (error) => {
                if (isComponentMounted) console.error('WS Error:', error);
            };

            socketRef.current.onclose = (e) => {
                if (isComponentMounted) {
                    console.log('WS Disconnected. Code:', e.code);
                }
            };
        };

        loadInitialData();

        return () => {
            isComponentMounted = false;
            if (socketRef.current) {
                if (socketRef.current.readyState === WebSocket.OPEN || socketRef.current.readyState === WebSocket.CONNECTING) {
                    socketRef.current.close(1000, "Component unmounted");
                }
                socketRef.current = null;
            }
        };
    }, [screening.id]);

    const toggleSeat = (seatId) => {
        if (bookedSeatIds.includes(seatId)) return;
        
        setSelectedSeats(prev => 
            prev.includes(seatId) 
                ? prev.filter(id => id !== seatId) 
                : [...prev, seatId]
        );
    };

    const handleBooking = () => {
        if (!userId) {
            alert('Please login to book seats.');
            return;
        }
        if (selectedSeats.length === 0) return;

        bookingService.create(userId, screening.id, selectedSeats)
            .then(() => {
                setBookedSeatIds(prev => [...prev, ...selectedSeats]);
                setSelectedSeats([]);
                alert('Booking successful!');
            })
            .catch(err => alert('Error: ' + err.message));
    };

    // Group seats by row
    const rows = allSeats.reduce((acc, seat) => {
        acc[seat.rowNumber] = acc[seat.rowNumber] || [];
        acc[seat.rowNumber].push(seat);
        return acc;
    }, {});

    return (
        <div className="seat-picker-container">
            <h2>Seat Selection for: {screening.movie.title}</h2>
            {!userId && <p className="login-warning">⚠️ You must be logged in to book seats.</p>}
            <p>Time: {new Date(screening.startTime).toLocaleString()}</p>
            
            <div className="seats-grid">
                <div className="screen-display">SCREEN</div>
                
                {Object.keys(rows).map(rowNum => (
                    <div key={rowNum} className="seat-row">
                        <span className="row-label">{rowNum}</span>
                        {rows[rowNum].map(seat => {
                            const isBooked = bookedSeatIds.includes(seat.id);
                            const isSelected = selectedSeats.includes(seat.id);
                            
                            return (
                                <div
                                    key={seat.id}
                                    onClick={() => toggleSeat(seat.id)}
                                    className={`seat ${isBooked ? 'booked' : ''} ${isSelected ? 'selected' : ''}`}
                                >
                                    {seat.seatNumber}
                                </div>
                            );
                        })}
                    </div>
                ))}
            </div>

            <div className="seat-legend">
                <div className="legend-item">
                    <div className="seat"></div>
                    <span>Available</span>
                </div>
                <div className="legend-item">
                    <div className="seat selected"></div>
                    <span>Selected</span>
                </div>
                <div className="legend-item">
                    <div className="seat booked"></div>
                    <span>Booked</span>
                </div>
            </div>

            <div className="seat-picker-actions">
                <button onClick={onBack}>Back to Repertoire</button>
                <button 
                    onClick={handleBooking} 
                    disabled={selectedSeats.length === 0}
                    className="book-btn"
                >
                    Book Selected Seats ({selectedSeats.length})
                </button>
            </div>
        </div>
    );
};

export default SeatPicker;
