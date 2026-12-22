export function today() {
    return toDateInputValue(new Date());
}

function dateParts(value) {
    // Parsing a date-only string with Date would turn it into midnight UTC.
    if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
        return value.split('-');
    }

    const date = new Date(value);
    return [
        String(date.getFullYear()),
        String(date.getMonth() + 1).padStart(2, '0'),
        String(date.getDate()).padStart(2, '0')
    ];
}

export function formatDate(value) {
    if (!value) {
        return '';
    }

    const [year, month, day] = dateParts(value);
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return `${year} ${months[Number(month) - 1]} ${day}`;
}

export function toDateInputValue(value) {
    if (!value) {
        return '';
    }

    return dateParts(value).join('-');
}
