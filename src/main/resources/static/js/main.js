// Initialize any JS components
document.addEventListener('DOMContentLoaded', function() {
    // Initialize date pickers
    const datePickers = document.querySelectorAll('.date-picker');
    datePickers.forEach(picker => {
        picker.flatpickr({
            minDate: "today",
            dateFormat: "Y-m-d"
        });
    });

    // Initialize time pickers
    const timePickers = document.querySelectorAll('.time-picker');
    timePickers.forEach(picker => {
        picker.flatpickr({
            enableTime: true,
            noCalendar: true,
            dateFormat: "H:i",
            time_24hr: true
        });
    });
});