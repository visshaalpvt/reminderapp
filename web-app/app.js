/**
 * Tamil AI Voice Reminder - Web Application
 * JavaScript Logic
 */

// ===========================
// Constants & Configuration
// ===========================
const STORAGE_KEY = 'tamil_reminders';
const SETTINGS_KEY = 'tamil_reminder_settings';

const TAMIL_DAYS = {
    0: 'ஞாயிற்றுக்கிழமை',
    1: 'திங்கட்கிழமை',
    2: 'செவ்வாய்க்கிழமை',
    3: 'புதன்கிழமை',
    4: 'வியாழக்கிழமை',
    5: 'வெள்ளிக்கிழமை',
    6: 'சனிக்கிழமை'
};

const TAMIL_MONTHS = {
    0: 'ஜனவரி',
    1: 'பிப்ரவரி',
    2: 'மார்ச்',
    3: 'ஏப்ரல்',
    4: 'மே',
    5: 'ஜூன்',
    6: 'ஜூலை',
    7: 'ஆகஸ்ட்',
    8: 'செப்டம்பர்',
    9: 'அக்டோபர்',
    10: 'நவம்பர்',
    11: 'டிசம்பர்'
};

const OFFSET_LABELS = {
    0: 'நேரத்தில்',
    5: '5 நிமிடங்கள் முன்பு',
    15: '15 நிமிடங்கள் முன்பு',
    30: '30 நிமிடங்கள் முன்பு',
    60: '1 மணி நேரம் முன்பு',
    120: '2 மணி நேரம் முன்பு',
    1440: '1 நாள் முன்பு',
    2880: '2 நாட்கள் முன்பு'
};

const REPEAT_LABELS = {
    'none': 'ஒரு முறை மட்டும்',
    'daily': 'தினமும்',
    'weekly': 'வாரந்தோறும்',
    'monthly': 'மாதந்தோறும்'
};

const POLITE_CLOSINGS = [
    'தயவுசெய்து தயாராக இருங்கள்.',
    'நினைவில் கொள்ளுங்கள்.',
    'முன்னேற்பாடு செய்யுங்கள்.',
    'மறக்காமல் இருங்கள்.',
    'நன்றி.'
];

// ===========================
// State
// ===========================
let reminders = [];
let settings = {
    speechRate: 0.85,
    speechPitch: 1.0,
    soundEnabled: true,
    vibrationEnabled: true
};
let activeTimers = {};
let speechSynthesis = window.speechSynthesis;
let currentAlarmAudio = null;

// ===========================
// DOM Elements
// ===========================
const elements = {
    loadingScreen: document.getElementById('loading-screen'),
    remindersList: document.getElementById('remindersList'),
    emptyState: document.getElementById('emptyState'),
    addReminderBtn: document.getElementById('addReminderBtn'),
    reminderModal: document.getElementById('reminderModal'),
    reminderForm: document.getElementById('reminderForm'),
    modalTitle: document.getElementById('modalTitle'),
    closeModal: document.getElementById('closeModal'),
    cancelBtn: document.getElementById('cancelBtn'),
    alertModal: document.getElementById('alertModal'),
    alertTitle: document.getElementById('alertTitle'),
    alertDescription: document.getElementById('alertDescription'),
    alertTamilMessage: document.getElementById('alertTamilMessage'),
    alertTime: document.getElementById('alertTime'),
    stopBtn: document.getElementById('stopBtn'),
    snoozeBtn: document.getElementById('snoozeBtn'),
    settingsModal: document.getElementById('settingsModal'),
    settingsBtn: document.getElementById('settingsBtn'),
    closeSettings: document.getElementById('closeSettings'),
    testVoiceBtn: document.getElementById('testVoiceBtn'),
    speechRate: document.getElementById('speechRate'),
    speechPitch: document.getElementById('speechPitch'),
    speechRateValue: document.getElementById('speechRateValue'),
    speechPitchValue: document.getElementById('speechPitchValue'),
    soundEnabled: document.getElementById('soundEnabled'),
    vibrationEnabled: document.getElementById('vibrationEnabled'),
    clearAllBtn: document.getElementById('clearAllBtn'),
    toast: document.getElementById('toast'),
    totalReminders: document.getElementById('totalReminders'),
    activeReminders: document.getElementById('activeReminders'),
    todayReminders: document.getElementById('todayReminders'),
    // Form fields
    reminderId: document.getElementById('reminderId'),
    reminderTitle: document.getElementById('reminderTitle'),
    reminderDescription: document.getElementById('reminderDescription'),
    userName: document.getElementById('userName'),
    reminderDate: document.getElementById('reminderDate'),
    reminderTime: document.getElementById('reminderTime'),
    reminderOffset: document.getElementById('reminderOffset'),
    repeatType: document.getElementById('repeatType')
};

// ===========================
// Initialization
// ===========================
document.addEventListener('DOMContentLoaded', init);

let serviceWorker = null;

function init() {
    loadSettings();
    loadReminders();
    setupEventListeners();
    requestNotificationPermission();
    setDefaultDateTime();
    registerServiceWorker();

    // Hide loading screen
    setTimeout(() => {
        elements.loadingScreen.classList.add('hidden');
    }, 1500);

    // Start checking reminders
    startReminderChecker();
}

// Register Service Worker for background notifications
async function registerServiceWorker() {
    if ('serviceWorker' in navigator) {
        try {
            const registration = await navigator.serviceWorker.register('/sw.js');
            serviceWorker = registration;
            console.log('✅ Service Worker registered:', registration.scope);

            // Request permission for periodic background sync
            if ('periodicSync' in registration) {
                const status = await navigator.permissions.query({
                    name: 'periodic-background-sync',
                });
                if (status.state === 'granted') {
                    await registration.periodicSync.register('check-reminders', {
                        minInterval: 60 * 1000 // Check every minute
                    });
                    console.log('✅ Periodic background sync registered');
                }
            }

            // Sync existing reminders to Service Worker
            syncRemindersToServiceWorker();

        } catch (error) {
            console.error('❌ Service Worker registration failed:', error);
        }
    } else {
        console.warn('⚠️ Service Workers not supported');
    }
}

// Send reminders to Service Worker for background scheduling
function syncRemindersToServiceWorker() {
    if (navigator.serviceWorker.controller) {
        reminders.filter(r => r.isEnabled && !r.isCompleted).forEach(reminder => {
            navigator.serviceWorker.controller.postMessage({
                type: 'SCHEDULE_REMINDER',
                reminder: reminder
            });
        });
    }
}


function loadSettings() {
    const savedSettings = localStorage.getItem(SETTINGS_KEY);
    if (savedSettings) {
        settings = { ...settings, ...JSON.parse(savedSettings) };
    }

    // Apply to UI
    elements.speechRate.value = settings.speechRate;
    elements.speechPitch.value = settings.speechPitch;
    elements.speechRateValue.textContent = settings.speechRate;
    elements.speechPitchValue.textContent = settings.speechPitch;
    elements.soundEnabled.checked = settings.soundEnabled;
    elements.vibrationEnabled.checked = settings.vibrationEnabled;
}

function saveSettings() {
    localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
}

function loadReminders() {
    const savedReminders = localStorage.getItem(STORAGE_KEY);
    if (savedReminders) {
        reminders = JSON.parse(savedReminders);
    }
    renderReminders();
    updateStats();
}

function saveReminders() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(reminders));
    updateStats();
}

// ===========================
// Event Listeners
// ===========================
function setupEventListeners() {
    // Add Reminder
    elements.addReminderBtn.addEventListener('click', openAddModal);
    elements.closeModal.addEventListener('click', closeReminderModal);
    elements.cancelBtn.addEventListener('click', closeReminderModal);
    elements.reminderForm.addEventListener('submit', handleFormSubmit);

    // Modal overlay click
    elements.reminderModal.querySelector('.modal-overlay').addEventListener('click', closeReminderModal);
    elements.settingsModal.querySelector('.modal-overlay').addEventListener('click', closeSettingsModal);

    // Settings
    elements.settingsBtn.addEventListener('click', openSettingsModal);
    elements.closeSettings.addEventListener('click', closeSettingsModal);
    elements.speechRate.addEventListener('input', updateSpeechRate);
    elements.speechPitch.addEventListener('input', updateSpeechPitch);
    elements.soundEnabled.addEventListener('change', () => {
        settings.soundEnabled = elements.soundEnabled.checked;
        saveSettings();
    });
    elements.vibrationEnabled.addEventListener('change', () => {
        settings.vibrationEnabled = elements.vibrationEnabled.checked;
        saveSettings();
    });
    elements.clearAllBtn.addEventListener('click', clearAllReminders);

    // Test Voice
    elements.testVoiceBtn.addEventListener('click', testTamilVoice);

    // Alert actions
    elements.stopBtn.addEventListener('click', stopAlarm);
    elements.snoozeBtn.addEventListener('click', snoozeAlarm);
}

// ===========================
// Modal Functions
// ===========================
function openAddModal() {
    elements.modalTitle.textContent = 'நினைவூட்டல் சேர்';
    elements.reminderForm.reset();
    elements.reminderId.value = '';
    setDefaultDateTime();
    elements.reminderModal.classList.add('active');
}

function openEditModal(id) {
    const reminder = reminders.find(r => r.id === id);
    if (!reminder) return;

    elements.modalTitle.textContent = 'நினைவூட்டலைத் திருத்து';
    elements.reminderId.value = reminder.id;
    elements.reminderTitle.value = reminder.title;
    elements.reminderDescription.value = reminder.description;
    elements.userName.value = reminder.userName || '';
    elements.reminderDate.value = reminder.date;
    elements.reminderTime.value = reminder.time;
    elements.reminderOffset.value = reminder.offset;
    elements.repeatType.value = reminder.repeatType;

    elements.reminderModal.classList.add('active');
}

function closeReminderModal() {
    elements.reminderModal.classList.remove('active');
}

function openSettingsModal() {
    elements.settingsModal.classList.add('active');
}

function closeSettingsModal() {
    elements.settingsModal.classList.remove('active');
}

function setDefaultDateTime() {
    const now = new Date();
    // Add 5 minutes to ensure it's always in the future
    now.setMinutes(now.getMinutes() + 5);

    // Round up to next 5-minute interval for cleaner time
    const minutes = Math.ceil(now.getMinutes() / 5) * 5;
    now.setMinutes(minutes);
    now.setSeconds(0);

    elements.reminderDate.value = now.toISOString().split('T')[0];

    // Format time as HH:MM
    const hours = String(now.getHours()).padStart(2, '0');
    const mins = String(now.getMinutes()).padStart(2, '0');
    elements.reminderTime.value = `${hours}:${mins}`;

    elements.reminderDate.min = new Date().toISOString().split('T')[0];
}

// ===========================
// Form Handling
// ===========================
function handleFormSubmit(e) {
    e.preventDefault();

    const id = elements.reminderId.value || generateId();
    const title = elements.reminderTitle.value.trim();
    const description = elements.reminderDescription.value.trim();
    const userName = elements.userName.value.trim();
    const date = elements.reminderDate.value;
    const time = elements.reminderTime.value;
    const offset = parseInt(elements.reminderOffset.value);
    const repeatType = elements.repeatType.value;

    // Validate future time
    const reminderDateTime = new Date(`${date}T${time}`);
    const alarmTime = new Date(reminderDateTime.getTime() - offset * 60000);
    const now = new Date();

    if (alarmTime <= now) {
        // Calculate how far in the past
        const diffMinutes = Math.round((now - alarmTime) / 60000);
        let errorMsg = 'தேர்ந்தெடுக்கப்பட்ட நேரம் கடந்துவிட்டது!';

        if (diffMinutes < 60) {
            errorMsg += ` (${diffMinutes} நிமிடங்கள் முன்பு)`;
        } else {
            const hours = Math.round(diffMinutes / 60);
            errorMsg += ` (${hours} மணி நேரம் முன்பு)`;
        }

        showToast(errorMsg);

        // Highlight the time field
        elements.reminderTime.style.borderColor = '#DC3545';
        elements.reminderTime.style.animation = 'shake 0.5s ease';
        setTimeout(() => {
            elements.reminderTime.style.borderColor = '';
            elements.reminderTime.style.animation = '';
        }, 2000);

        return;
    }

    const reminder = {
        id,
        title,
        description,
        userName,
        date,
        time,
        offset,
        repeatType,
        isEnabled: true,
        isCompleted: false,
        createdAt: Date.now()
    };

    if (elements.reminderId.value) {
        // Update existing
        const index = reminders.findIndex(r => r.id === id);
        if (index !== -1) {
            reminders[index] = { ...reminders[index], ...reminder };
            showToast('நினைவூட்டல் புதுப்பிக்கப்பட்டது');
        }
    } else {
        // Add new
        reminders.push(reminder);
        showToast('நினைவூட்டல் சேர்க்கப்பட்டது');
    }

    saveReminders();
    renderReminders();
    scheduleReminder(reminder);
    closeReminderModal();
}

// ===========================
// Reminder Rendering
// ===========================
function renderReminders() {
    if (reminders.length === 0) {
        elements.emptyState.style.display = 'block';
        elements.remindersList.style.display = 'none';
        return;
    }

    elements.emptyState.style.display = 'none';
    elements.remindersList.style.display = 'flex';

    // Sort by date/time
    const sortedReminders = [...reminders].sort((a, b) => {
        const dateA = new Date(`${a.date}T${a.time}`);
        const dateB = new Date(`${b.date}T${b.time}`);
        return dateA - dateB;
    });

    elements.remindersList.innerHTML = sortedReminders.map(reminder => `
        <div class="reminder-card ${!reminder.isEnabled ? 'disabled' : ''}" data-id="${reminder.id}">
            <div class="reminder-header">
                <div class="reminder-info">
                    <h3 class="reminder-title">${escapeHtml(reminder.title)}</h3>
                    <p class="reminder-description">${escapeHtml(reminder.description)}</p>
                </div>
                <div class="reminder-actions">
                    <label class="reminder-toggle">
                        <input type="checkbox" ${reminder.isEnabled ? 'checked' : ''} 
                               onchange="toggleReminder('${reminder.id}')">
                        <span class="slider"></span>
                    </label>
                    <button class="reminder-btn" onclick="openEditModal('${reminder.id}')" title="Edit">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                            <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                        </svg>
                    </button>
                    <button class="reminder-btn delete" onclick="deleteReminder('${reminder.id}')" title="Delete">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <polyline points="3 6 5 6 21 6"/>
                            <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                        </svg>
                    </button>
                </div>
            </div>
            <div class="reminder-meta">
                <span class="meta-item">
                    <span class="icon">📅</span>
                    ${formatDate(reminder.date)}
                </span>
                <span class="meta-item">
                    <span class="icon">⏰</span>
                    ${formatTime(reminder.time)}
                </span>
                ${reminder.offset > 0 ? `
                    <span class="meta-item">
                        <span class="icon">🔔</span>
                        ${OFFSET_LABELS[reminder.offset] || `${reminder.offset} நிமிடங்கள் முன்பு`}
                    </span>
                ` : ''}
                ${reminder.repeatType !== 'none' ? `
                    <span class="meta-item">
                        <span class="icon">🔁</span>
                        ${REPEAT_LABELS[reminder.repeatType]}
                    </span>
                ` : ''}
            </div>
        </div>
    `).join('');
}

function updateStats() {
    const now = new Date();
    const today = now.toISOString().split('T')[0];

    elements.totalReminders.textContent = reminders.length;
    elements.activeReminders.textContent = reminders.filter(r => r.isEnabled && !r.isCompleted).length;
    elements.todayReminders.textContent = reminders.filter(r => r.date === today && r.isEnabled).length;
}

// ===========================
// Reminder Actions
// ===========================
function toggleReminder(id) {
    const reminder = reminders.find(r => r.id === id);
    if (reminder) {
        reminder.isEnabled = !reminder.isEnabled;
        saveReminders();
        renderReminders();

        if (reminder.isEnabled) {
            scheduleReminder(reminder);
        } else {
            cancelReminder(id);
        }
    }
}

function deleteReminder(id) {
    if (confirm('இந்த நினைவூட்டலை நீக்க விரும்புகிறீர்களா?')) {
        reminders = reminders.filter(r => r.id !== id);
        cancelReminder(id);
        saveReminders();
        renderReminders();
        showToast('நினைவூட்டல் நீக்கப்பட்டது');
    }
}

function clearAllReminders() {
    if (confirm('அனைத்து நினைவூட்டல்களையும் நீக்க விரும்புகிறீர்களா?')) {
        Object.keys(activeTimers).forEach(id => clearTimeout(activeTimers[id]));
        activeTimers = {};
        reminders = [];
        saveReminders();
        renderReminders();
        closeSettingsModal();
        showToast('அனைத்தும் நீக்கப்பட்டது');
    }
}

// ===========================
// Alarm Scheduling
// ===========================
function scheduleReminder(reminder) {
    if (!reminder.isEnabled) return;

    // Cancel existing timer for this reminder
    cancelReminder(reminder.id);

    const reminderDateTime = new Date(`${reminder.date}T${reminder.time}`);
    const alarmTime = new Date(reminderDateTime.getTime() - reminder.offset * 60000);
    const now = new Date();
    const delay = alarmTime.getTime() - now.getTime();

    if (delay > 0) {
        // Schedule in main thread
        activeTimers[reminder.id] = setTimeout(() => {
            triggerAlarm(reminder);
        }, delay);

        // Also schedule in Service Worker for background support
        if (navigator.serviceWorker && navigator.serviceWorker.controller) {
            navigator.serviceWorker.controller.postMessage({
                type: 'SCHEDULE_REMINDER',
                reminder: reminder
            });
        }

        console.log(`Scheduled: ${reminder.title} in ${Math.round(delay / 1000 / 60)} minutes`);
    }
}

function cancelReminder(id) {
    if (activeTimers[id]) {
        clearTimeout(activeTimers[id]);
        delete activeTimers[id];
    }
}

function startReminderChecker() {
    // Schedule all active reminders
    reminders.filter(r => r.isEnabled && !r.isCompleted).forEach(scheduleReminder);

    // Check every minute for any missed reminders
    setInterval(() => {
        reminders.filter(r => r.isEnabled && !r.isCompleted).forEach(reminder => {
            const reminderDateTime = new Date(`${reminder.date}T${reminder.time}`);
            const alarmTime = new Date(reminderDateTime.getTime() - reminder.offset * 60000);
            const now = new Date();

            // If alarm time is within the last minute and not scheduled
            if (alarmTime <= now && alarmTime >= new Date(now.getTime() - 60000) && !activeTimers[reminder.id]) {
                triggerAlarm(reminder);
            }
        });
    }, 30000);
}

// ===========================
// Alarm Triggering
// ===========================
let currentAlarmReminder = null;

function triggerAlarm(reminder) {
    currentAlarmReminder = reminder;

    // Show alert modal
    elements.alertTitle.textContent = reminder.title;
    elements.alertDescription.textContent = reminder.description;
    elements.alertTamilMessage.textContent = formatTamilMessage(reminder);
    elements.alertTime.textContent = formatTime(reminder.time);
    elements.alertModal.classList.add('active');

    // Play alarm sound
    if (settings.soundEnabled) {
        playAlarmSound();
    }

    // Vibrate
    if (settings.vibrationEnabled && navigator.vibrate) {
        navigator.vibrate([500, 200, 500, 200, 500]);
    }

    // Speak in Tamil
    speakTamilMessage(formatTamilMessage(reminder));

    // Show browser notification
    showNotification(reminder);
}

function stopAlarm() {
    elements.alertModal.classList.remove('active');

    // Stop sound
    if (currentAlarmAudio) {
        currentAlarmAudio.pause();
        currentAlarmAudio = null;
    }

    // Stop speech
    speechSynthesis.cancel();

    // Stop vibration
    if (navigator.vibrate) {
        navigator.vibrate(0);
    }

    // Mark as completed or reschedule if repeating
    if (currentAlarmReminder) {
        if (currentAlarmReminder.repeatType !== 'none') {
            rescheduleRepeating(currentAlarmReminder);
        } else {
            currentAlarmReminder.isCompleted = true;
        }
        saveReminders();
        renderReminders();
    }

    currentAlarmReminder = null;
}

function snoozeAlarm() {
    elements.alertModal.classList.remove('active');

    // Stop sound and speech
    if (currentAlarmAudio) {
        currentAlarmAudio.pause();
        currentAlarmAudio = null;
    }
    speechSynthesis.cancel();
    if (navigator.vibrate) navigator.vibrate(0);

    // Reschedule for 5 minutes later
    if (currentAlarmReminder) {
        const snoozeTime = new Date(Date.now() + 5 * 60000);
        const snoozeReminder = {
            ...currentAlarmReminder,
            id: generateId(),
            date: snoozeTime.toISOString().split('T')[0],
            time: snoozeTime.toTimeString().slice(0, 5),
            offset: 0
        };

        scheduleReminder(snoozeReminder);
        showToast('5 நிமிடங்களில் மீண்டும் நினைவூட்டப்படும்');
    }

    currentAlarmReminder = null;
}

function rescheduleRepeating(reminder) {
    const currentDate = new Date(`${reminder.date}T${reminder.time}`);
    let nextDate;

    switch (reminder.repeatType) {
        case 'daily':
            nextDate = new Date(currentDate.getTime() + 24 * 60 * 60 * 1000);
            break;
        case 'weekly':
            nextDate = new Date(currentDate.getTime() + 7 * 24 * 60 * 60 * 1000);
            break;
        case 'monthly':
            nextDate = new Date(currentDate);
            nextDate.setMonth(nextDate.getMonth() + 1);
            break;
        default:
            return;
    }

    reminder.date = nextDate.toISOString().split('T')[0];
    reminder.isCompleted = false;
    scheduleReminder(reminder);
}

// ===========================
// Audio
// ===========================
function playAlarmSound() {
    // Create a beeping sound using Web Audio API
    try {
        const audioContext = new (window.AudioContext || window.webkitAudioContext)();

        function playBeep() {
            const oscillator = audioContext.createOscillator();
            const gainNode = audioContext.createGain();

            oscillator.connect(gainNode);
            gainNode.connect(audioContext.destination);

            oscillator.frequency.value = 800;
            oscillator.type = 'sine';

            gainNode.gain.setValueAtTime(0.5, audioContext.currentTime);
            gainNode.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.5);

            oscillator.start(audioContext.currentTime);
            oscillator.stop(audioContext.currentTime + 0.5);
        }

        // Play beeps in a pattern
        playBeep();
        setTimeout(playBeep, 600);
        setTimeout(playBeep, 1200);

        // Repeat pattern if alarm is still active
        currentAlarmAudio = {
            pause: () => { },
            interval: setInterval(() => {
                if (elements.alertModal.classList.contains('active')) {
                    playBeep();
                    setTimeout(playBeep, 600);
                    setTimeout(playBeep, 1200);
                }
            }, 3000)
        };

        currentAlarmAudio.pause = () => {
            clearInterval(currentAlarmAudio.interval);
        };

    } catch (e) {
        console.error('Audio error:', e);
    }
}

// ===========================
// Text-to-Speech
// ===========================
function speakTamilMessage(message) {
    if (!speechSynthesis) return;

    speechSynthesis.cancel();

    const utterance = new SpeechSynthesisUtterance(message);
    utterance.lang = 'ta-IN';
    utterance.rate = settings.speechRate;
    utterance.pitch = settings.speechPitch;
    utterance.volume = 1;

    // Try to find Tamil voice
    const voices = speechSynthesis.getVoices();
    const tamilVoice = voices.find(v => v.lang.includes('ta')) ||
        voices.find(v => v.lang.includes('hi')) ||
        voices[0];

    if (tamilVoice) {
        utterance.voice = tamilVoice;
    }

    // Repeat speech while alarm is active
    utterance.onend = () => {
        if (elements.alertModal.classList.contains('active')) {
            setTimeout(() => {
                speakTamilMessage(message);
            }, 2000);
        }
    };

    speechSynthesis.speak(utterance);
}

function testTamilVoice() {
    const testMessage = 'வணக்கம்! இது தமிழ் AI நினைவூட்டல். உங்களுக்கு நன்றி!';

    speechSynthesis.cancel();

    const utterance = new SpeechSynthesisUtterance(testMessage);
    utterance.lang = 'ta-IN';
    utterance.rate = settings.speechRate;
    utterance.pitch = settings.speechPitch;

    const voices = speechSynthesis.getVoices();
    const tamilVoice = voices.find(v => v.lang.includes('ta'));

    if (tamilVoice) {
        utterance.voice = tamilVoice;
        showToast('தமிழ் குரல் கிடைக்கிறது ✓');
    } else {
        showToast('தமிழ் குரல் கிடைக்கவில்லை - default voice used');
    }

    speechSynthesis.speak(utterance);
}

function updateSpeechRate() {
    settings.speechRate = parseFloat(elements.speechRate.value);
    elements.speechRateValue.textContent = settings.speechRate;
    saveSettings();
}

function updateSpeechPitch() {
    settings.speechPitch = parseFloat(elements.speechPitch.value);
    elements.speechPitchValue.textContent = settings.speechPitch;
    saveSettings();
}

// ===========================
// Tamil Text Formatting
// ===========================
function formatTamilMessage(reminder) {
    let message = '';

    // Add greeting with name
    if (reminder.userName) {
        message += `${reminder.userName}, `;
    }

    message += 'இது உங்கள் நினைவூட்டல். ';

    // Add time description
    const timeDesc = formatRelativeTime(reminder.date, reminder.time);
    message += `${timeDesc} ${reminder.title}`;

    // Add description
    if (reminder.description) {
        message += `. ${reminder.description}`;
    }

    // Add polite closing
    message += '. ';
    message += POLITE_CLOSINGS[Math.floor(Math.random() * POLITE_CLOSINGS.length)];

    return message;
}

function formatRelativeTime(dateStr, timeStr) {
    const reminderDate = new Date(`${dateStr}T${timeStr}`);
    const now = new Date();
    const tomorrow = new Date(now);
    tomorrow.setDate(tomorrow.getDate() + 1);

    const hour = reminderDate.getHours();
    const minute = reminderDate.getMinutes();

    let period;
    if (hour < 5) period = 'இரவு';
    else if (hour < 12) period = 'காலை';
    else if (hour < 16) period = 'மதியம்';
    else if (hour < 19) period = 'மாலை';
    else period = 'இரவு';

    const hour12 = hour % 12 || 12;
    const timeStr2 = minute === 0 ?
        `${period} ${hour12} மணிக்கு` :
        `${period} ${hour12} மணி ${minute} நிமிடத்திற்கு`;

    // Check if today
    if (dateStr === now.toISOString().split('T')[0]) {
        return `இன்று ${timeStr2}`;
    }

    // Check if tomorrow
    if (dateStr === tomorrow.toISOString().split('T')[0]) {
        return `நாளை ${timeStr2}`;
    }

    // Use day name if within a week
    const dayDiff = Math.ceil((reminderDate - now) / (1000 * 60 * 60 * 24));
    if (dayDiff <= 7) {
        const dayName = TAMIL_DAYS[reminderDate.getDay()];
        return `${dayName} ${timeStr2}`;
    }

    // Use full date
    const monthName = TAMIL_MONTHS[reminderDate.getMonth()];
    const day = reminderDate.getDate();
    return `${monthName} ${day} ஆம் தேதி ${timeStr2}`;
}

// ===========================
// Notifications
// ===========================
function requestNotificationPermission() {
    if ('Notification' in window && Notification.permission === 'default') {
        Notification.requestPermission();
    }
}

function showNotification(reminder) {
    if ('Notification' in window && Notification.permission === 'granted') {
        const notification = new Notification('🔔 நினைவூட்டல்!', {
            body: `${reminder.title}\n${reminder.description}`,
            icon: 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><text y=".9em" font-size="90">🔔</text></svg>',
            tag: reminder.id,
            requireInteraction: true
        });

        notification.onclick = () => {
            window.focus();
            notification.close();
        };
    }
}

// ===========================
// Utility Functions
// ===========================
function generateId() {
    return Date.now().toString(36) + Math.random().toString(36).substr(2);
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function formatDate(dateStr) {
    const date = new Date(dateStr);
    const day = date.getDate();
    const month = TAMIL_MONTHS[date.getMonth()];
    const dayName = TAMIL_DAYS[date.getDay()];
    return `${month} ${day}, ${dayName}`;
}

function formatTime(timeStr) {
    const [hours, minutes] = timeStr.split(':');
    const hour = parseInt(hours);
    const period = hour >= 12 ? 'PM' : 'AM';
    const hour12 = hour % 12 || 12;
    return `${hour12}:${minutes} ${period}`;
}

function showToast(message) {
    elements.toast.textContent = message;
    elements.toast.classList.add('show');

    setTimeout(() => {
        elements.toast.classList.remove('show');
    }, 3000);
}

// Load voices on load (some browsers need this)
if (speechSynthesis) {
    speechSynthesis.onvoiceschanged = () => {
        console.log('Voices loaded:', speechSynthesis.getVoices().length);
    };
}
