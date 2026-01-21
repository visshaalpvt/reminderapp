/**
 * Tamil AI Voice Reminder - Service Worker
 * Handles background notifications and offline functionality
 */

const CACHE_NAME = 'tamil-reminder-v1';
const CACHE_FILES = [
    '/',
    '/index.html',
    '/styles.css',
    '/app.js'
];

// Install event - cache files
self.addEventListener('install', (event) => {
    console.log('[ServiceWorker] Installing...');
    event.waitUntil(
        caches.open(CACHE_NAME)
            .then((cache) => {
                console.log('[ServiceWorker] Caching files');
                return cache.addAll(CACHE_FILES);
            })
            .then(() => self.skipWaiting())
    );
});

// Activate event - clean old caches
self.addEventListener('activate', (event) => {
    console.log('[ServiceWorker] Activating...');
    event.waitUntil(
        caches.keys().then((cacheNames) => {
            return Promise.all(
                cacheNames.filter((cacheName) => {
                    return cacheName !== CACHE_NAME;
                }).map((cacheName) => {
                    return caches.delete(cacheName);
                })
            );
        }).then(() => self.clients.claim())
    );
});

// Fetch event - serve from cache
self.addEventListener('fetch', (event) => {
    event.respondWith(
        caches.match(event.request)
            .then((response) => {
                return response || fetch(event.request);
            })
    );
});

// Handle messages from main app
self.addEventListener('message', (event) => {
    console.log('[ServiceWorker] Message received:', event.data);

    if (event.data.type === 'SCHEDULE_REMINDER') {
        scheduleReminderNotification(event.data.reminder);
    } else if (event.data.type === 'CANCEL_REMINDER') {
        // Cancel is handled by clearing scheduled notifications
        console.log('[ServiceWorker] Canceling reminder:', event.data.id);
    } else if (event.data.type === 'CHECK_REMINDERS') {
        checkReminders();
    }
});

// Schedule a reminder notification
function scheduleReminderNotification(reminder) {
    const reminderDateTime = new Date(`${reminder.date}T${reminder.time}`);
    const alarmTime = new Date(reminderDateTime.getTime() - reminder.offset * 60000);
    const delay = alarmTime.getTime() - Date.now();

    if (delay > 0) {
        console.log(`[ServiceWorker] Scheduling ${reminder.title} in ${Math.round(delay / 1000 / 60)} minutes`);

        // Use setTimeout for scheduling (limited but works for short durations)
        setTimeout(() => {
            showNotification(reminder);
        }, delay);
    }
}

// Show notification
function showNotification(reminder) {
    const tamilMessage = formatTamilMessage(reminder);

    const options = {
        body: `${reminder.description}\n\n${tamilMessage}`,
        icon: '/icon-192.png',
        badge: '/icon-72.png',
        tag: `reminder-${reminder.id}`,
        requireInteraction: true,
        vibrate: [500, 200, 500, 200, 500],
        actions: [
            { action: 'stop', title: '✓ நிறுத்து' },
            { action: 'snooze', title: '⏰ 5 நிமிடம்' }
        ],
        data: reminder
    };

    self.registration.showNotification(`🔔 ${reminder.title}`, options);
}

// Handle notification click
self.addEventListener('notificationclick', (event) => {
    const notification = event.notification;
    const reminder = notification.data;
    const action = event.action;

    notification.close();

    if (action === 'snooze') {
        // Snooze for 5 minutes
        const snoozeTime = new Date(Date.now() + 5 * 60000);
        const snoozeReminder = {
            ...reminder,
            date: snoozeTime.toISOString().split('T')[0],
            time: snoozeTime.toTimeString().slice(0, 5),
            offset: 0
        };
        scheduleReminderNotification(snoozeReminder);

    } else {
        // Stop - open the app
        event.waitUntil(
            clients.matchAll({ type: 'window' }).then((clientList) => {
                // Focus existing window or open new one
                for (const client of clientList) {
                    if (client.url.includes('localhost:3000') && 'focus' in client) {
                        return client.focus();
                    }
                }
                if (clients.openWindow) {
                    return clients.openWindow('/');
                }
            })
        );
    }
});

// Check reminders from localStorage (called periodically)
function checkReminders() {
    // This is a workaround - in production, use IndexedDB
    console.log('[ServiceWorker] Checking reminders...');
}

// Format Tamil message (simplified version)
function formatTamilMessage(reminder) {
    let message = '';

    if (reminder.userName) {
        message += `${reminder.userName}, `;
    }

    message += 'இது உங்கள் நினைவூட்டல். ';
    message += reminder.title;

    if (reminder.description) {
        message += `. ${reminder.description}`;
    }

    message += '. தயவுசெய்து கவனியுங்கள்.';

    return message;
}

// Periodic background sync (if supported)
self.addEventListener('periodicsync', (event) => {
    if (event.tag === 'check-reminders') {
        event.waitUntil(checkReminders());
    }
});

// Push notification handler (for server-sent notifications)
self.addEventListener('push', (event) => {
    console.log('[ServiceWorker] Push received');

    let data = {};
    if (event.data) {
        data = event.data.json();
    }

    const options = {
        body: data.body || 'நினைவூட்டல் வந்துள்ளது!',
        icon: '/icon-192.png',
        badge: '/icon-72.png',
        tag: data.tag || 'reminder',
        requireInteraction: true,
        vibrate: [500, 200, 500, 200, 500]
    };

    event.waitUntil(
        self.registration.showNotification(data.title || '🔔 நினைவூட்டல்', options)
    );
});

console.log('[ServiceWorker] Loaded');
