(() => {
  'use strict';

  const STORAGE_KEY = 'vitdating-web-state-v1';
  const THEME_KEY = 'vitdating-color-scheme';
  const ACCOUNTS_KEY = 'vitdating-accounts-v1';
  const SESSION_KEY = 'vitdating-session-v1';

  const INTENT_LABELS = {
    long_term: 'Long-term',
    open_to_serious: 'Open to serious',
    casual: 'Casual',
    new_friends: 'New friends',
    figuring_out: 'Figuring it out',
  };

  const CAMPUS_LABELS = {
    bibwewadi: 'Bibwewadi',
    kondhwa: 'Kondhwa',
  };

  const RESIDENCE_LABELS = {
    hostel: 'Hostel',
    pg: 'PG',
    day_scholar: 'Day Scholar',
  };

  const GENDER_LABELS = {
    woman: 'Woman',
    man: 'Man',
    non_binary: 'Non-binary',
  };

  // Authentic VIT Pune student profiles grounded in 0001_schema.sql
  const PROFILES = [
    {
      id: 'p1',
      name: 'Aarohi Deshmukh',
      age: 20,
      gender: 'woman',
      campus: 'bibwewadi',
      branch: 'Computer Engineering',
      year: 2027,
      residence: 'pg',
      intent: 'open_to_serious',
      bio: 'Splitting time between compiler labs, FC Road cold brews, and chasing golden hour on Sinhagad.',
      interests: ['FC Road Cafes', 'Sinhagad Treks', 'Specialty Coffee', 'Photography', 'Indie Music'],
      prompts: [
        { q: 'Best spot after a 4 PM lab', a: 'Filter coffee near Bibwewadi gate, then a long walk before traffic hits.' },
        { q: 'My ideal Sunday in Pune', a: '6 AM Sinhagad climb, misal on the way back, and an indie playlist.' },
      ],
      palette: ['#9E2A4A', '#3D1524', '#D4B47B'],
      likesYou: true,
      replies: [
        'Hey! Just saw we matched — are you surviving the semester labs too?',
        'Haha honestly FC Road coffee sounds way better than debugging right now ☕',
        'I’m usually around Bibwewadi till 5 PM! What branch are you in?',
      ],
    },
    {
      id: 'p2',
      name: 'Kabir Kulkarni',
      age: 21,
      gender: 'man',
      campus: 'kondhwa',
      branch: 'AI & Data Science',
      year: 2026,
      residence: 'hostel',
      intent: 'long_term',
      bio: 'Hackathon regular, Formula 1 Sunday ritualist, and always down for late-night Pune street food.',
      interests: ['Hackathons', 'Formula 1', 'Pune Street Food', 'Badminton', 'UI & Design'],
      prompts: [
        { q: 'Unpopular VIT opinion', a: 'Kondhwa campus sunsets beat every cafe rooftop in Koregaon Park.' },
        { q: 'Green flag I look for', a: 'Someone who gets excited about random side projects and good chai.' },
      ],
      palette: ['#2A5BA3', '#132440', '#8FB8F8'],
      likesYou: true,
      replies: [
        'Ayy, glad we matched! Kondhwa or Bibwewadi?',
        'Did you watch the last F1 race? That final lap had me yelling in the hostel corridor.',
        'Let’s grab chai sometime between lectures!',
      ],
    },
    {
      id: 'p3',
      name: 'Meera Joshi',
      age: 19,
      gender: 'woman',
      campus: 'bibwewadi',
      branch: 'Information Technology',
      year: 2028,
      residence: 'day_scholar',
      intent: 'new_friends',
      bio: 'Film club nerd, morning runner, and constantly hunting for the best quiet reading corners in Pune.',
      interests: ['Cinema', 'Reading', 'Morning Runs', 'Indie Music', 'Dance'],
      prompts: [
        { q: 'Currently obsessed with', a: 'A24 soundtracks and trying every bookshop on JM Road.' },
        { q: 'Two truths and a lie', a: 'I ran a half marathon, I’ve never missed an 8 AM lecture, I bake sourdough.' },
      ],
      palette: ['#8C6D3F', '#2E2212', '#F4ECDE'],
      likesYou: true,
      replies: [
        'Hey there! Loved your prompt — what’s the last great movie you watched?',
        'JM Road bookshops + iced matcha is elite weekend energy.',
      ],
    },
    {
      id: 'p4',
      name: 'Rohan Patwardhan',
      age: 21,
      gender: 'man',
      campus: 'bibwewadi',
      branch: 'Mechanical Engineering',
      year: 2026,
      residence: 'pg',
      intent: 'casual',
      bio: 'Baja SAE workshop regular by day, badminton & gym by evening. Will rate your playlist.',
      interests: ['Badminton', 'Gym & Lifting', 'Formula 1', 'Weekend Trips', 'Gaming'],
      prompts: [
        { q: 'Way to my heart', a: 'Challenging me to a best-of-three badminton match and losing gracefully.' },
        { q: 'Weekend plan', a: 'Mulshi drive if the weather holds, otherwise co-op gaming with friends.' },
      ],
      palette: ['#1B7356', '#0D2E23', '#6DD4AE'],
      likesYou: false,
      replies: [
        'Yo! Thanks for the match. Up for a badminton game this week?',
        'Mulshi is unbeatable right after a drizzle.',
      ],
    },
    {
      id: 'p5',
      name: 'Ananya Gokhale',
      age: 20,
      gender: 'woman',
      campus: 'kondhwa',
      branch: 'ENTC',
      year: 2027,
      residence: 'hostel',
      intent: 'open_to_serious',
      bio: 'Designing interfaces, sketching in cafes, and trying not to buy more film rolls.',
      interests: ['UI & Design', 'Photography', 'FC Road Cafes', 'Specialty Coffee', 'Weekend Trips'],
      prompts: [
        { q: 'Most spontaneous thing I did', a: 'Took a 5 AM train to Lonavala with two friends and a 35mm camera.' },
        { q: 'Ask me about', a: 'My Figma component library or the best vada pav near Kondhwa.' },
      ],
      palette: ['#7A2E4D', '#24121B', '#EB91AB'],
      likesYou: true,
      replies: [
        'Hey! So nice matching with you ✨',
        'I’m always looking for new photo walk buddies around Pune!',
      ],
    },
    {
      id: 'p6',
      name: 'Vivaan Sharma',
      age: 22,
      gender: 'man',
      campus: 'bibwewadi',
      branch: 'Computer Engineering',
      year: 2025,
      residence: 'pg',
      intent: 'figuring_out',
      bio: 'Final-year placement survivor. Football on turf, late-night dosa runs, and indie gigs.',
      interests: ['Football', 'Indie Music', 'Pune Street Food', 'Hackathons', 'Cinema'],
      prompts: [
        { q: 'Life motto right now', a: 'Submit the assignment at 11:58 PM, celebrate at 12:05 AM.' },
        { q: 'Favorite Pune ritual', a: 'Post-turf cold coffee and endless debates about music.' },
      ],
      palette: ['#4D3B6E', '#191426', '#C8B6FF'],
      likesYou: true,
      replies: [
        'Hey! Placement prep finally gave me a breather — how’s your week going?',
        'Turf football + late night dosa is unbeatable.',
      ],
    },
  ];

  // Generate crisp editorial SVG portrait art (works 100% offline)
  function createPortraitDataUrl(profile, slideIndex = 0) {
    const [c1, c2, c3] = profile.palette;
    const initials = profile.name
      .split(' ')
      .map((w) => w[0])
      .join('')
      .slice(0, 2);

    const patterns = [
      `<circle cx="310" cy="110" r="140" fill="${c3}" fill-opacity="0.22"/>
       <circle cx="90" cy="420" r="170" fill="${c1}" fill-opacity="0.45"/>`,
      `<rect x="40" y="60" width="260" height="320" rx="130" fill="${c3}" fill-opacity="0.18"/>
       <circle cx="320" cy="390" r="130" fill="${c1}" fill-opacity="0.4"/>`,
      `<path d="M0,320 Q180,220 400,340 L400,520 L0,520 Z" fill="${c3}" fill-opacity="0.2"/>
       <circle cx="200" cy="180" r="110" fill="${c1}" fill-opacity="0.35"/>`,
    ];

    const svg = `
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 520">
        <defs>
          <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="${c1}"/>
            <stop offset="100%" stop-color="${c2}"/>
          </linearGradient>
        </defs>
        <rect width="400" height="520" fill="url(#bg)"/>
        ${patterns[slideIndex % patterns.length]}
        <circle cx="200" cy="195" r="78" fill="rgba(255,255,255,0.12)" stroke="rgba(255,255,255,0.28)" stroke-width="2"/>
        <text x="200" y="213" text-anchor="middle" font-family="Georgia, serif" font-size="52" font-weight="700" fill="rgba(255,255,255,0.92)">${initials}</text>
      </svg>
    `.trim();

    return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
  }

  function formatTime(ts) {
    return new Date(ts).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  function defaultState() {
    const now = Date.now();
    return {
      activeView: 'match',
      campusFilter: 'all',
      intentFilter: 'all',
      swiped: {}, // id -> 'like' | 'pass' | 'super_like'
      swipeHistory: [], // stack for rewind
      matches: ['p3', 'p5'], // pre-seeded mutual matches so Messaging works immediately
      activeChatId: 'p3',
      unread: { p5: 1 },
      messages: {
        p3: [
          {
            id: 'm1',
            sender: 'them',
            text: 'Hey! Loved that you are at VIT too. Which campus are you usually on?',
            ts: now - 1000 * 60 * 42,
          },
          {
            id: 'm2',
            sender: 'me',
            text: 'Mostly Bibwewadi! Always around the library or FC Road after 4 PM.',
            ts: now - 1000 * 60 * 35,
          },
          {
            id: 'm3',
            sender: 'them',
            text: 'No way, same! Have you been to the new specialty coffee spot near gate 2?',
            ts: now - 1000 * 60 * 18,
          },
        ],
        p5: [
          {
            id: 'm4',
            sender: 'them',
            text: 'Hey! Just matched — love your interests. Kondhwa or Bibwewadi?',
            ts: now - 1000 * 60 * 9,
          },
        ],
      },
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw);
      return { ...defaultState(), ...parsed };
    } catch {
      return defaultState();
    }
  }

  let state = loadState();
  const cardSlideIndex = {}; // id -> 0..2

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors
    }
  }

  // DOM References
  const navTabs = document.querySelectorAll('.nav-tab');
  const views = {
    match: document.getElementById('view-match'),
    scroll: document.getElementById('view-scroll'),
    messages: document.getElementById('view-messages'),
  };

  const unreadBadge = document.getElementById('unreadBadge');
  const campusPills = document.querySelectorAll('.campus-pills .chip-btn');
  const deckCountLabel = document.getElementById('deckCountLabel');
  const cardStack = document.getElementById('cardStack');
  const deckEmpty = document.getElementById('deckEmpty');
  const rewindBtn = document.getElementById('rewindBtn');
  const passBtn = document.getElementById('passBtn');
  const superLikeBtn = document.getElementById('superLikeBtn');
  const likeBtn = document.getElementById('likeBtn');
  const resetDeckBtn = document.getElementById('resetDeckBtn');
  const switchToScrollBtn = document.getElementById('switchToScrollBtn');

  const scrollFeed = document.getElementById('scrollFeed');
  const scrollRailDots = document.getElementById('scrollRailDots');
  const scrollCounter = document.getElementById('scrollCounter');

  const chatWorkspace = document.querySelector('.chat-workspace');
  const matchesRail = document.getElementById('matchesRail');
  const matchesCount = document.getElementById('matchesCount');
  const threadList = document.getElementById('threadList');
  const chatEmptyState = document.getElementById('chatEmptyState');
  const chatActive = document.getElementById('chatActive');
  const chatBackBtn = document.getElementById('chatBackBtn');
  const chatPeerProfileBtn = document.getElementById('chatPeerProfileBtn');
  const chatPeerAvatar = document.getElementById('chatPeerAvatar');
  const chatPeerName = document.getElementById('chatPeerName');
  const chatPeerMeta = document.getElementById('chatPeerMeta');
  const chatMessages = document.getElementById('chatMessages');
  const icebreakersBar = document.getElementById('icebreakersBar');
  const chatComposer = document.getElementById('chatComposer');
  const messageInput = document.getElementById('messageInput');
  const unmatchBtn = document.getElementById('unmatchBtn');
  const goMatchFromChatBtn = document.getElementById('goMatchFromChatBtn');

  const matchModal = document.getElementById('matchModal');
  const matchModalSub = document.getElementById('matchModalSub');
  const matchModalAvatar = document.getElementById('matchModalAvatar');
  const matchSharedInterests = document.getElementById('matchSharedInterests');
  const matchSendMessageBtn = document.getElementById('matchSendMessageBtn');
  const matchKeepSwipingBtn = document.getElementById('matchKeepSwipingBtn');

  const profileModal = document.getElementById('profileModal');
  const profileModalTitle = document.getElementById('profileModalTitle');
  const profileModalBody = document.getElementById('profileModalBody');
  const closeProfileModalBtn = document.getElementById('closeProfileModalBtn');

  const filterModal = document.getElementById('filterModal');
  const filterBtn = document.getElementById('filterBtn');
  const filterIntent = document.getElementById('filterIntent');
  const filterCampus = document.getElementById('filterCampus');
  const applyFiltersBtn = document.getElementById('applyFiltersBtn');
  const resetAllDemoBtn = document.getElementById('resetAllDemoBtn');
  const themeToggleBtn = document.getElementById('themeToggleBtn');

  // Auth & Photo Upload DOM
  const authGate = document.getElementById('authGate');
  const appShell = document.getElementById('appShell');
  const tabSignIn = document.getElementById('tabSignIn');
  const tabSignUp = document.getElementById('tabSignUp');
  const signInForm = document.getElementById('signInForm');
  const signUpForm = document.getElementById('signUpForm');
  const signInBanner = document.getElementById('signInBanner');
  const signUpBanner = document.getElementById('signUpBanner');
  const signUpDropzone = document.getElementById('signUpDropzone');
  const signUpPhotoInput = document.getElementById('signUpPhotoInput');
  const signUpUploadBtn = document.getElementById('signUpUploadBtn');
  const signUpPhotoGrid = document.getElementById('signUpPhotoGrid');

  const accountBtn = document.getElementById('accountBtn');
  const topbarAvatar = document.getElementById('topbarAvatar');
  const topbarUserName = document.getElementById('topbarUserName');
  const accountModal = document.getElementById('accountModal');
  const closeAccountModalBtn = document.getElementById('closeAccountModalBtn');
  const accountSummary = document.getElementById('accountSummary');
  const accountGenderSelect = document.getElementById('accountGenderSelect');
  const accountDropzone = document.getElementById('accountDropzone');
  const accountPhotoInput = document.getElementById('accountPhotoInput');
  const accountUploadBtn = document.getElementById('accountUploadBtn');
  const accountPhotoGrid = document.getElementById('accountPhotoGrid');
  const signOutBtn = document.getElementById('signOutBtn');

  let signUpPhotos = [];

  let lastMatchedId = null;
  let scrollObserver = null;

  // ==========================================================================
  // Theme Toggle (Modern Web Guidance: meta[name="color-scheme"] + localStorage)
  // ==========================================================================
  const metaColorScheme = document.querySelector('meta[name="color-scheme"]');
  const darkMedia = window.matchMedia('(prefers-color-scheme: dark)');

  function getEffectiveTheme() {
    if (metaColorScheme.content === 'dark') return 'dark';
    if (metaColorScheme.content === 'light') return 'light';
    return darkMedia.matches ? 'dark' : 'light';
  }

  themeToggleBtn.addEventListener('click', () => {
    const current = getEffectiveTheme();
    const target = current === 'dark' ? 'light' : 'dark';
    const system = darkMedia.matches ? 'dark' : 'light';

    if (target === system) {
      localStorage.removeItem(THEME_KEY);
      metaColorScheme.content = 'light dark';
    } else {
      localStorage.setItem(THEME_KEY, target);
      metaColorScheme.content = target;
    }
  });

  window.addEventListener('storage', (e) => {
    if (e.key === THEME_KEY) {
      metaColorScheme.content = e.newValue === 'light' || e.newValue === 'dark' ? e.newValue : 'light dark';
    }
  });

  // ==========================================================================
  // Dialog Light-Dismiss Fallback (for browsers without <dialog closedby="any">)
  // ==========================================================================
  if (!('closedBy' in HTMLDialogElement.prototype)) {
    const outside = (e, dialog) => {
      const r = dialog.getBoundingClientRect();
      return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    };
    for (const dialog of document.querySelectorAll('dialog[closedby="any"]')) {
      let pressedOutside = false;
      dialog.addEventListener('pointerdown', (e) => {
        pressedOutside = outside(e, dialog);
      });
      dialog.addEventListener('pointerup', (e) => {
        if (pressedOutside && outside(e, dialog)) dialog.close();
      });
    }
  }

  // ==========================================================================
  // Filtering & Navigation
  // ==========================================================================
  function getTargetGenderForUser() {
    const user = getCurrentUser();
    if (!user || !user.gender) return null;
    if (user.gender === 'man') return 'woman';
    if (user.gender === 'woman') return 'man';
    return null; // non_binary sees all profiles
  }

  function getFilteredProfiles(excludeSwiped = false) {
    const targetGender = getTargetGenderForUser();
    return PROFILES.filter((p) => {
      if (targetGender && p.gender !== targetGender) return false;
      if (state.campusFilter !== 'all' && p.campus !== state.campusFilter) return false;
      if (state.intentFilter !== 'all' && p.intent !== state.intentFilter) return false;
      if (excludeSwiped && state.swiped[p.id]) return false;
      return true;
    });
  }

  function switchView(viewName) {
    state.activeView = viewName;
    saveState();

    navTabs.forEach((tab) => {
      const active = tab.dataset.view === viewName;
      tab.classList.toggle('is-active', active);
      tab.setAttribute('aria-pressed', String(active));
    });

    Object.entries(views).forEach(([key, el]) => {
      el.hidden = key !== viewName;
      el.classList.toggle('is-active', key === viewName);
    });

    if (viewName === 'match') renderDeck();
    if (viewName === 'scroll') renderScrollFeed();
    if (viewName === 'messages') renderMessagesView();
  }

  navTabs.forEach((tab) => {
    tab.addEventListener('click', () => switchView(tab.dataset.view));
  });

  function updateUnreadBadge() {
    const total = Object.values(state.unread).reduce((sum, n) => sum + n, 0);
    unreadBadge.textContent = String(total);
    unreadBadge.hidden = total === 0;
  }

  // ==========================================================================
  // VIEW 1: MATCH DECK
  // ==========================================================================
  function renderDeck() {
    const remaining = getFilteredProfiles(true);
    cardStack.innerHTML = '';

    campusPills.forEach((pill) => {
      pill.classList.toggle('is-selected', pill.dataset.campus === state.campusFilter);
    });

    const targetGender = getTargetGenderForUser();
    const genderHint = targetGender === 'woman' ? 'women' : targetGender === 'man' ? 'men' : 'all genders';
    deckCountLabel.textContent =
      remaining.length > 0
        ? `Showing ${genderHint} · ${remaining.length} verified @vit.edu profile${remaining.length === 1 ? '' : 's'} in deck`
        : `All caught up (${genderHint}) in this filter`;

    const hasCards = remaining.length > 0;
    deckEmpty.hidden = hasCards;
    passBtn.disabled = !hasCards;
    superLikeBtn.disabled = !hasCards;
    likeBtn.disabled = !hasCards;
    rewindBtn.disabled = state.swipeHistory.length === 0;

    if (!hasCards) return;

    // Render top 3 cards (bottom to top)
    const visible = remaining.slice(0, 3).reverse();
    visible.forEach((profile, idx) => {
      const depth = visible.length - 1 - idx; // 0 = top card
      const card = buildSwipeCard(profile, depth);
      cardStack.appendChild(card);
    });
  }

  function buildSwipeCard(profile, depth) {
    const slide = cardSlideIndex[profile.id] || 0;
    const card = document.createElement('article');
    card.className = 'swipe-card';
    card.dataset.id = profile.id;
    if (depth === 1) card.classList.add('is-behind');
    if (depth >= 2) card.classList.add('is-far-behind');

    const prompt = profile.prompts[slide % profile.prompts.length];
    const barsHtml = [0, 1, 2]
      .map((i) => `<span class="photo-bar ${i === slide ? 'is-active' : ''}"></span>`)
      .join('');

    const chipsHtml = profile.interests
      .slice(0, 3)
      .map((int) => `<span class="mini-chip">${int}</span>`)
      .join('');

    card.innerHTML = `
      <div class="card-media">
        <img class="card-portrait-art" src="${createPortraitDataUrl(profile, slide)}" alt="${profile.name} portrait">
        <div class="card-gradient-scrim"></div>
        <div class="photo-bars">${barsHtml}</div>
        <div class="photo-tap-zones">
          <button type="button" class="photo-tap-zone" data-dir="-1" aria-label="Previous photo slide"></button>
          <button type="button" class="photo-tap-zone" data-dir="1" aria-label="Next photo slide"></button>
        </div>
        <span class="swipe-stamp stamp-like">LIKE</span>
        <span class="swipe-stamp stamp-pass">PASS</span>
        <span class="swipe-stamp stamp-super">SUPER LIKE</span>
        <div class="card-overlay-info">
          <div class="card-badges-row">
            <span class="badge-glass">✓ @vit.edu</span>
            <span class="badge-glass">${CAMPUS_LABELS[profile.campus]}</span>
            <span class="badge-glass">${INTENT_LABELS[profile.intent]}</span>
          </div>
          <div class="card-name-row">
            <h2 class="card-name">${profile.name}</h2>
            <span class="card-age">${profile.age}</span>
          </div>
          <p class="card-meta">${profile.branch} · Class of ${profile.year} · ${RESIDENCE_LABELS[profile.residence]}</p>
          <div class="card-prompt-slide">
            <p class="card-prompt-q">${prompt.q}</p>
            <p class="card-prompt-a">${prompt.a}</p>
          </div>
        </div>
      </div>
      <div class="card-footer-strip">
        <div class="interest-chips-inline">${chipsHtml}</div>
        <button type="button" class="info-open-btn" aria-label="View full profile of ${profile.name}">Profile</button>
      </div>
    `;

    card.querySelectorAll('.photo-tap-zone').forEach((zone) => {
      zone.addEventListener('click', (e) => {
        e.stopPropagation();
        const dir = Number(zone.dataset.dir);
        const next = ((cardSlideIndex[profile.id] || 0) + dir + 3) % 3;
        cardSlideIndex[profile.id] = next;
        renderDeck();
      });
    });

    card.querySelector('.info-open-btn').addEventListener('click', (e) => {
      e.stopPropagation();
      openProfileModal(profile);
    });

    if (depth === 0) {
      attachDragHandlers(card, profile);
    }

    return card;
  }

  function attachDragHandlers(card, profile) {
    let startX = 0;
    let startY = 0;
    let dx = 0;
    let dy = 0;
    let dragging = false;

    const likeStamp = card.querySelector('.stamp-like');
    const passStamp = card.querySelector('.stamp-pass');
    const superStamp = card.querySelector('.stamp-super');

    card.addEventListener('pointerdown', (e) => {
      if (e.target.closest('button')) return;
      dragging = true;
      startX = e.clientX;
      startY = e.clientY;
      card.classList.add('is-dragging');
      card.setPointerCapture(e.pointerId);
    });

    card.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      dx = e.clientX - startX;
      dy = e.clientY - startY;
      const rot = dx * 0.05;
      card.style.transform = `translate(${dx}px, ${dy}px) rotate(${rot}deg)`;

      likeStamp.style.opacity = String(Math.max(0, Math.min(1, dx / 95)));
      passStamp.style.opacity = String(Math.max(0, Math.min(1, -dx / 95)));
      superStamp.style.opacity = String(Math.max(0, Math.min(1, -dy / 95)));
    });

    const finishDrag = () => {
      if (!dragging) return;
      dragging = false;
      card.classList.remove('is-dragging');

      if (dx > 105) {
        commitSwipe(profile.id, 'like', card);
      } else if (dx < -105) {
        commitSwipe(profile.id, 'pass', card);
      } else if (dy < -110) {
        commitSwipe(profile.id, 'super_like', card);
      } else {
        card.style.transform = '';
        likeStamp.style.opacity = '0';
        passStamp.style.opacity = '0';
        superStamp.style.opacity = '0';
      }
      dx = 0;
      dy = 0;
    };

    card.addEventListener('pointerup', finishDrag);
    card.addEventListener('pointercancel', finishDrag);
  }

  function commitSwipe(profileId, direction, cardEl = null) {
    const profile = PROFILES.find((p) => p.id === profileId);
    if (!profile) return;

    const finalize = () => {
      state.swiped[profileId] = direction;
      state.swipeHistory.push({ id: profileId, direction });

      const isMatch =
        (direction === 'like' && profile.likesYou) ||
        (direction === 'super_like' && (profile.likesYou || true));

      if (isMatch && !state.matches.includes(profileId)) {
        state.matches.unshift(profileId);
        state.messages[profileId] = state.messages[profileId] || [];
        state.unread[profileId] = (state.unread[profileId] || 0) + 1;
        saveState();
        updateUnreadBadge();
        renderDeck();
        openMatchModal(profile);
      } else {
        saveState();
        renderDeck();
      }
    };

    const topCard = cardEl || cardStack.querySelector(`.swipe-card[data-id="${profileId}"]`);
    if (topCard) {
      const tx = direction === 'like' ? 460 : direction === 'pass' ? -460 : 0;
      const ty = direction === 'super_like' ? -480 : 30;
      const rot = direction === 'like' ? 18 : direction === 'pass' ? -18 : 0;
      topCard.style.transform = `translate(${tx}px, ${ty}px) rotate(${rot}deg)`;
      topCard.style.opacity = '0';
      setTimeout(finalize, 200);
    } else {
      finalize();
    }
  }

  function rewindLastSwipe() {
    const last = state.swipeHistory.pop();
    if (!last) return;
    delete state.swiped[last.id];
    saveState();
    renderDeck();
  }

  passBtn.addEventListener('click', () => {
    const next = getFilteredProfiles(true)[0];
    if (next) commitSwipe(next.id, 'pass');
  });

  likeBtn.addEventListener('click', () => {
    const next = getFilteredProfiles(true)[0];
    if (next) commitSwipe(next.id, 'like');
  });

  superLikeBtn.addEventListener('click', () => {
    const next = getFilteredProfiles(true)[0];
    if (next) commitSwipe(next.id, 'super_like');
  });

  rewindBtn.addEventListener('click', rewindLastSwipe);

  campusPills.forEach((pill) => {
    pill.addEventListener('click', () => {
      state.campusFilter = pill.dataset.campus;
      saveState();
      renderDeck();
    });
  });

  resetDeckBtn.addEventListener('click', () => {
    state.swiped = {};
    state.swipeHistory = [];
    saveState();
    renderDeck();
  });

  switchToScrollBtn.addEventListener('click', () => switchView('scroll'));

  // Keyboard shortcuts in Match view
  document.addEventListener('keydown', (e) => {
    if (state.activeView !== 'match') return;
    if (document.querySelector('dialog[open]')) return;
    if (e.target.matches('input, textarea, select')) return;

    const next = getFilteredProfiles(true)[0];
    if (e.key === 'ArrowLeft' && next) {
      e.preventDefault();
      commitSwipe(next.id, 'pass');
    } else if (e.key === 'ArrowRight' && next) {
      e.preventDefault();
      commitSwipe(next.id, 'like');
    } else if (e.key === 'ArrowUp' && next) {
      e.preventDefault();
      commitSwipe(next.id, 'super_like');
    } else if ((e.key === 'z' || e.key === 'Z') && state.swipeHistory.length > 0) {
      e.preventDefault();
      rewindLastSwipe();
    }
  });

  // ==========================================================================
  // VIEW 2: SCROLL FEED (Scroll Snap + scrollsnapchange / IntersectionObserver)
  // ==========================================================================
  function renderScrollFeed() {
    const profiles = getFilteredProfiles(false);
    scrollFeed.innerHTML = '';
    scrollRailDots.innerHTML = '';

    if (scrollObserver) {
      scrollObserver.disconnect();
      scrollObserver = null;
    }

    profiles.forEach((profile, index) => {
      const isLiked = state.swiped[profile.id] === 'like' || state.swiped[profile.id] === 'super_like';
      const isMatched = state.matches.includes(profile.id);

      const card = document.createElement('article');
      card.className = 'scroll-card';
      card.id = `scroll-profile-${profile.id}`;
      card.dataset.index = String(index);
      card.tabIndex = -1;

      const promptsHtml = profile.prompts
        .map(
          (pr) => `
          <div class="prompt-block">
            <p class="prompt-q">${pr.q}</p>
            <p class="prompt-a">${pr.a}</p>
          </div>`
        )
        .join('');

      const interestsHtml = profile.interests
        .map((i) => `<span class="mini-chip">${i}</span>`)
        .join('');

      card.innerHTML = `
        <div class="scroll-card-media">
          <img class="card-portrait-art" src="${createPortraitDataUrl(profile, index)}" alt="${profile.name} portrait">
          <div class="card-gradient-scrim"></div>
          <div class="card-overlay-info">
            <div class="card-badges-row">
              <span class="badge-glass">✓ @vit.edu</span>
              <span class="badge-glass">${CAMPUS_LABELS[profile.campus]}</span>
            </div>
            <div class="card-name-row">
              <h2 class="card-name">${profile.name}</h2>
              <span class="card-age">${profile.age}</span>
            </div>
            <p class="card-meta">${profile.branch} · ${profile.year}</p>
          </div>
        </div>
        <div class="scroll-card-body">
          <div>
            <p class="scroll-card-bio">${profile.bio}</p>
          </div>
          ${promptsHtml}
          <div class="interests-wrap">${interestsHtml}</div>
          <div class="scroll-card-actions">
            <button type="button" class="scroll-action-btn ${isLiked ? 'is-liked' : ''}" data-action="like">
              <span aria-hidden="true">♥</span>
              <span>${isLiked ? 'Liked' : 'Like'}</span>
            </button>
            <button type="button" class="scroll-action-btn is-super" data-action="super">
              <span aria-hidden="true">★</span>
              <span>Super Like</span>
            </button>
            ${
              isMatched
                ? `<button type="button" class="btn-primary" data-action="message">Message</button>`
                : ''
            }
          </div>
        </div>
      `;

      card.querySelector('[data-action="like"]').addEventListener('click', () => {
        commitSwipe(profile.id, 'like');
        renderScrollFeed();
      });

      card.querySelector('[data-action="super"]').addEventListener('click', () => {
        commitSwipe(profile.id, 'super_like');
        renderScrollFeed();
      });

      const msgBtn = card.querySelector('[data-action="message"]');
      if (msgBtn) {
        msgBtn.addEventListener('click', () => openChatWith(profile.id));
      }

      scrollFeed.appendChild(card);

      // Rail dot
      const dot = document.createElement('button');
      dot.type = 'button';
      dot.className = 'rail-dot';
      dot.dataset.targetId = card.id;
      dot.setAttribute('aria-label', `Jump to ${profile.name}`);
      if (index === 0) dot.setAttribute('aria-current', 'location');
      dot.addEventListener('click', () => {
        card.scrollIntoView({ behavior: 'smooth', block: 'start' });
        setActiveScrollTarget(card.id, index, profiles.length);
      });
      scrollRailDots.appendChild(dot);
    });

    setActiveScrollTarget(profiles[0] ? `scroll-profile-${profiles[0].id}` : '', 0, profiles.length);

    // Sync active dot with scrollsnapchange or IntersectionObserver fallback
    if ('onscrollsnapchange' in HTMLElement.prototype) {
      scrollFeed.onscrollsnapchange = (event) => {
        const target = event.snapTargetBlock;
        if (target && target.id) {
          setActiveScrollTarget(target.id, Number(target.dataset.index || 0), profiles.length);
        }
      };
    } else {
      const cards = scrollFeed.querySelectorAll('.scroll-card');
      scrollObserver = new IntersectionObserver(
        (entries) => {
          const visible = entries
            .filter((entry) => entry.isIntersecting)
            .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
          if (visible) {
            setActiveScrollTarget(
              visible.target.id,
              Number(visible.target.dataset.index || 0),
              profiles.length
            );
          }
        },
        { root: scrollFeed, threshold: [0.35, 0.7] }
      );
      cards.forEach((c) => scrollObserver.observe(c));
    }
  }

  function setActiveScrollTarget(targetId, index, total) {
    scrollCounter.textContent = total > 0 ? `${index + 1} / ${total}` : '0 / 0';
    scrollRailDots.querySelectorAll('.rail-dot').forEach((dot) => {
      if (dot.dataset.targetId === targetId) {
        dot.setAttribute('aria-current', 'location');
      } else {
        dot.removeAttribute('aria-current');
      }
    });
  }

  // ==========================================================================
  // VIEW 3: MESSAGING & MATCHES
  // ==========================================================================
  function renderMessagesView() {
    const matchedProfiles = state.matches
      .map((id) => PROFILES.find((p) => p.id === id))
      .filter(Boolean);

    matchesCount.textContent = String(matchedProfiles.length);
    matchesRail.innerHTML = '';
    threadList.innerHTML = '';

    matchedProfiles.forEach((profile) => {
      const initials = profile.name
        .split(' ')
        .map((w) => w[0])
        .join('')
        .slice(0, 2);

      // Rail avatar
      const railItem = document.createElement('button');
      railItem.type = 'button';
      railItem.className = 'match-rail-item';
      railItem.innerHTML = `
        <div class="avatar-circle" style="background: linear-gradient(135deg, ${profile.palette[0]}, ${profile.palette[1]})">${initials}</div>
        <span class="match-rail-name">${profile.name.split(' ')[0]}</span>
      `;
      railItem.addEventListener('click', () => openChatWith(profile.id));
      matchesRail.appendChild(railItem);

      // Thread list row
      const msgs = state.messages[profile.id] || [];
      const lastMsg = msgs[msgs.length - 1];
      const isUnread = (state.unread[profile.id] || 0) > 0;
      const isActive = state.activeChatId === profile.id;

      const row = document.createElement('button');
      row.type = 'button';
      row.className = `thread-item ${isActive ? 'is-active' : ''}`;
      row.setAttribute('role', 'listitem');
      row.innerHTML = `
        <div class="avatar-circle" style="width:44px;height:44px;font-size:0.95rem;background:linear-gradient(135deg, ${profile.palette[0]}, ${profile.palette[1]})">${initials}</div>
        <div class="thread-item-body">
          <div class="thread-item-top">
            <span class="thread-name">${profile.name}</span>
            <span class="thread-time">${lastMsg ? formatTime(lastMsg.ts) : 'New'}</span>
          </div>
          <p class="thread-preview">${lastMsg ? lastMsg.text : 'Say hi — send an icebreaker!'}</p>
        </div>
        ${isUnread ? '<span class="unread-dot" aria-label="Unread message"></span>' : ''}
      `;
      row.addEventListener('click', () => openChatWith(profile.id));
      threadList.appendChild(row);
    });

    const activeProfile = PROFILES.find((p) => p.id === state.activeChatId);
    if (!activeProfile || !state.matches.includes(activeProfile.id)) {
      chatEmptyState.hidden = false;
      chatActive.hidden = true;
      chatWorkspace.classList.remove('is-thread-open');
    } else {
      renderActiveChat(activeProfile);
    }
  }

  function openChatWith(profileId) {
    state.activeChatId = profileId;
    state.unread[profileId] = 0;
    saveState();
    updateUnreadBadge();
    if (state.activeView !== 'messages') {
      switchView('messages');
    } else {
      renderMessagesView();
    }
    chatWorkspace.classList.add('is-thread-open');
    messageInput.focus();
  }

  function renderActiveChat(profile) {
    chatEmptyState.hidden = true;
    chatActive.hidden = false;
    chatWorkspace.classList.add('is-thread-open');

    const initials = profile.name
      .split(' ')
      .map((w) => w[0])
      .join('')
      .slice(0, 2);

    chatPeerAvatar.textContent = initials;
    chatPeerAvatar.style.background = `linear-gradient(135deg, ${profile.palette[0]}, ${profile.palette[1]})`;
    chatPeerName.textContent = profile.name;
    chatPeerMeta.textContent = `${CAMPUS_LABELS[profile.campus]} · ${profile.branch} (${profile.year})`;

    const msgs = state.messages[profile.id] || [];
    chatMessages.innerHTML = '';

    if (msgs.length === 0) {
      const intro = document.createElement('div');
      intro.className = 'typing-indicator';
      intro.style.alignSelf = 'center';
      intro.textContent = `You matched with ${profile.name}! Pick an icebreaker below or say hello.`;
      chatMessages.appendChild(intro);
    } else {
      msgs.forEach((m, idx) => {
        const isLatest = idx === msgs.length - 1;
        const row = document.createElement('div');
        row.className = `message-row ${m.sender === 'me' ? 'is-mine' : 'is-theirs'} ${isLatest ? 'is-latest' : ''}`;
        row.innerHTML = `
          <div class="message-bubble"></div>
          <span class="message-meta">${formatTime(m.ts)}${m.sender === 'me' ? ' · Read' : ''}</span>
        `;
        row.querySelector('.message-bubble').textContent = m.text;
        chatMessages.appendChild(row);
      });
    }

    // Icebreakers tailored to the match's interests
    const starters = [
      `Hey ${profile.name.split(' ')[0]}! ${profile.interests[0]} this week?`,
      `Fellow @vit.edu student here — how's ${profile.branch} treating you?`,
      `Love your prompt! Best spot near ${CAMPUS_LABELS[profile.campus]}?`,
    ];
    icebreakersBar.innerHTML = '';
    starters.forEach((text) => {
      const chip = document.createElement('button');
      chip.type = 'button';
      chip.className = 'icebreaker-chip';
      chip.textContent = text;
      chip.addEventListener('click', () => sendMessage(profile.id, text));
      icebreakersBar.appendChild(chip);
    });

    // Scroll latest message into view
    const latest = chatMessages.querySelector('.is-latest');
    if (latest) {
      latest.scrollIntoView({ behavior: 'instant', block: 'end' });
    }
  }

  function sendMessage(profileId, text) {
    const clean = text.trim();
    if (!clean) return;

    state.messages[profileId] = state.messages[profileId] || [];
    state.messages[profileId].push({
      id: `m-${Date.now()}`,
      sender: 'me',
      text: clean,
      ts: Date.now(),
    });
    saveState();
    renderMessagesView();

    // Simulated live peer reply for interactive demo
    const profile = PROFILES.find((p) => p.id === profileId);
    if (!profile) return;

    const typing = document.createElement('div');
    typing.className = 'typing-indicator';
    typing.textContent = `${profile.name.split(' ')[0]} is typing…`;
    chatMessages.appendChild(typing);
    typing.scrollIntoView({ behavior: 'smooth', block: 'end' });

    setTimeout(() => {
      if (state.activeChatId !== profileId && !state.matches.includes(profileId)) return;
      const pool = profile.replies || ['Haha love that!'];
      const myCount = state.messages[profileId].filter((m) => m.sender === 'me').length;
      const replyText = pool[(myCount - 1) % pool.length];

      state.messages[profileId].push({
        id: `m-${Date.now()}`,
        sender: 'them',
        text: replyText,
        ts: Date.now(),
      });
      if (state.activeView !== 'messages' || state.activeChatId !== profileId) {
        state.unread[profileId] = (state.unread[profileId] || 0) + 1;
      }
      saveState();
      updateUnreadBadge();
      if (state.activeView === 'messages') renderMessagesView();
    }, 950);
  }

  chatComposer.addEventListener('submit', (e) => {
    e.preventDefault();
    if (!state.activeChatId) return;
    sendMessage(state.activeChatId, messageInput.value);
    messageInput.value = '';
  });

  chatBackBtn.addEventListener('click', () => {
    chatWorkspace.classList.remove('is-thread-open');
  });

  chatPeerProfileBtn.addEventListener('click', () => {
    const profile = PROFILES.find((p) => p.id === state.activeChatId);
    if (profile) openProfileModal(profile);
  });

  unmatchBtn.addEventListener('click', () => {
    if (!state.activeChatId) return;
    state.matches = state.matches.filter((id) => id !== state.activeChatId);
    delete state.unread[state.activeChatId];
    state.activeChatId = state.matches[0] || null;
    saveState();
    updateUnreadBadge();
    renderMessagesView();
  });

  goMatchFromChatBtn.addEventListener('click', () => switchView('match'));

  // ==========================================================================
  // Modals (<dialog>.showModal())
  // ==========================================================================
  function openMatchModal(profile) {
    lastMatchedId = profile.id;
    const initials = profile.name
      .split(' ')
      .map((w) => w[0])
      .join('')
      .slice(0, 2);

    matchModalSub.textContent = `You and ${profile.name} both liked each other on vit-dating.`;
    matchModalAvatar.textContent = initials;
    matchModalAvatar.style.background = `linear-gradient(135deg, ${profile.palette[0]}, ${profile.palette[1]})`;

    const youAvatarEl = matchModal.querySelector('.you-avatar');
    const user = getCurrentUser();
    if (youAvatarEl) {
      if (user && user.photos && user.photos.length > 0) {
        youAvatarEl.innerHTML = `<img src="${user.photos[0]}" alt="${user.name}">`;
      } else {
        youAvatarEl.textContent = user
          ? user.name.split(' ').map((w) => w[0]).join('').slice(0, 2).toUpperCase()
          : 'YOU';
      }
    }

    matchSharedInterests.innerHTML = profile.interests
      .slice(0, 3)
      .map((i) => `<span class="mini-chip">${i}</span>`)
      .join('');

    matchModal.showModal();
  }

  matchSendMessageBtn.addEventListener('click', () => {
    matchModal.close();
    if (lastMatchedId) openChatWith(lastMatchedId);
  });

  matchKeepSwipingBtn.addEventListener('click', () => {
    matchModal.close();
  });

  function openProfileModal(profile) {
    profileModalTitle.textContent = `${profile.name}, ${profile.age}`;
    profileModalBody.innerHTML = `
      <p class="editorial-subtitle">${CAMPUS_LABELS[profile.campus]} Campus · ${profile.branch} · Class of ${profile.year} · ${RESIDENCE_LABELS[profile.residence]}</p>
      <p style="margin:0;">${profile.bio}</p>
      ${profile.prompts
        .map(
          (pr) => `
          <div class="prompt-block">
            <p class="prompt-q">${pr.q}</p>
            <p class="prompt-a">${pr.a}</p>
          </div>`
        )
        .join('')}
      <div class="interests-wrap">
        ${profile.interests.map((i) => `<span class="mini-chip">${i}</span>`).join('')}
      </div>
    `;
    profileModal.showModal();
  }

  closeProfileModalBtn.addEventListener('click', () => profileModal.close());

  filterBtn.addEventListener('click', () => {
    filterIntent.value = state.intentFilter;
    filterCampus.value = state.campusFilter;
    filterModal.showModal();
  });

  filterModal.addEventListener('close', () => {
    if (filterModal.returnValue === 'apply') {
      state.intentFilter = filterIntent.value;
      state.campusFilter = filterCampus.value;
      saveState();
      if (state.activeView === 'match') renderDeck();
      if (state.activeView === 'scroll') renderScrollFeed();
    }
    filterModal.returnValue = '';
  });

  resetAllDemoBtn.addEventListener('click', () => {
    state = defaultState();
    saveState();
    updateUnreadBadge();
    filterModal.close();
    switchView(state.activeView);
  });

  // ==========================================================================
  // Auth (@vit.edu only), Sign In / Sign Up & Photo Upload
  // ==========================================================================
  function isValidVitEmail(email) {
    const clean = String(email || '').trim().toLowerCase();
    if (!clean || clean.includes('..')) return false;
    return /^[a-z0-9](?:[a-z0-9._+-]{0,62}[a-z0-9])?@vit\.edu$/.test(clean);
  }

  function loadAccounts() {
    try {
      return JSON.parse(localStorage.getItem(ACCOUNTS_KEY) || '{}');
    } catch {
      return {};
    }
  }

  function saveAccounts(accounts) {
    localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(accounts));
  }

  function getCurrentUser() {
    try {
      const email = localStorage.getItem(SESSION_KEY);
      if (!email) return null;
      const accounts = loadAccounts();
      return accounts[email] || null;
    } catch {
      return null;
    }
  }

  function setSession(email) {
    if (email) {
      localStorage.setItem(SESSION_KEY, email.toLowerCase());
    } else {
      localStorage.removeItem(SESSION_KEY);
    }
  }

  function showBanner(bannerEl, msg) {
    bannerEl.textContent = msg;
    bannerEl.hidden = false;
  }

  function hideBanner(bannerEl) {
    bannerEl.hidden = true;
    bannerEl.textContent = '';
  }

  // Sync aria-invalid with :user-invalid (Modern Web Guidance)
  const linkError = (el, shown) => {
    const errorId = el.dataset.error;
    if (!errorId) return;
    const ids = (el.getAttribute('aria-describedby') || '').split(/\s+/).filter((id) => id && id !== errorId);
    if (shown) ids.push(errorId);
    if (ids.length) el.setAttribute('aria-describedby', ids.join(' '));
    else el.removeAttribute('aria-describedby');
  };

  const syncFieldAria = (el) => {
    if (!el.matches?.('input, select, textarea')) return;
    let invalid = false;
    try {
      invalid = el.matches(':user-invalid');
    } catch {
      invalid = el.classList.contains('user-invalid-fallback');
    }
    el.setAttribute('aria-invalid', invalid ? 'true' : 'false');
    linkError(el, invalid);
  };

  [signInForm, signUpForm].forEach((form) => {
    form.addEventListener('blur', (e) => syncFieldAria(e.target), true);
    form.addEventListener('input', (e) => {
      if (e.target.hasAttribute('aria-invalid')) syncFieldAria(e.target);
    });
    form.addEventListener('invalid', (e) => syncFieldAria(e.target), true);
  });

  // Password show/hide toggles
  document.querySelectorAll('.toggle-pw-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      const input = document.getElementById(btn.dataset.target);
      if (!input) return;
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      btn.textContent = show ? 'Hide' : 'Show';
      btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
    });
  });

  // Switch between Sign In & Sign Up tabs
  function setAuthMode(mode) {
    const isIn = mode === 'signin';
    tabSignIn.classList.toggle('is-active', isIn);
    tabSignIn.setAttribute('aria-selected', String(isIn));
    tabSignUp.classList.toggle('is-active', !isIn);
    tabSignUp.setAttribute('aria-selected', String(!isIn));
    signInForm.hidden = !isIn;
    signUpForm.hidden = isIn;
    hideBanner(signInBanner);
    hideBanner(signUpBanner);
  }

  tabSignIn.addEventListener('click', () => setAuthMode('signin'));
  tabSignUp.addEventListener('click', () => setAuthMode('signup'));

  // Client-side image compression for localStorage-friendly photo uploads
  function compressImageFile(file) {
    return new Promise((resolve, reject) => {
      if (!file.type.startsWith('image/')) {
        reject(new Error('Only image files are supported.'));
        return;
      }
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          const maxDim = 720;
          let { width, height } = img;
          if (width > maxDim || height > maxDim) {
            if (width >= height) {
              height = Math.round((height * maxDim) / width);
              width = maxDim;
            } else {
              width = Math.round((width * maxDim) / height);
              height = maxDim;
            }
          }
          const canvas = document.createElement('canvas');
          canvas.width = width;
          canvas.height = height;
          const ctx = canvas.getContext('2d');
          ctx.drawImage(img, 0, 0, width, height);
          resolve(canvas.toDataURL('image/jpeg', 0.8));
        };
        img.onerror = () => reject(new Error('Could not read image.'));
        img.src = reader.result;
      };
      reader.onerror = () => reject(new Error('Failed to load file.'));
      reader.readAsDataURL(file);
    });
  }

  function renderPhotoGrid(gridEl, photos, onUpdate) {
    gridEl.innerHTML = '';
    photos.forEach((src, index) => {
      const thumb = document.createElement('div');
      thumb.className = 'photo-thumb';
      thumb.innerHTML = `
        <img src="${src}" alt="Uploaded profile photo ${index + 1}" title="Click to set as primary photo">
        ${index === 0 ? '<span class="photo-primary-badge">Primary</span>' : ''}
        <button type="button" class="photo-remove-btn" aria-label="Remove photo ${index + 1}">✕</button>
      `;

      thumb.querySelector('img').addEventListener('click', () => {
        if (index === 0) return;
        const next = [...photos];
        const [chosen] = next.splice(index, 1);
        next.unshift(chosen);
        onUpdate(next);
      });

      thumb.querySelector('.photo-remove-btn').addEventListener('click', () => {
        const next = photos.filter((_, i) => i !== index);
        onUpdate(next);
      });

      gridEl.appendChild(thumb);
    });
  }

  async function handlePhotoFiles(fileList, currentPhotos, onUpdate) {
    const slotsLeft = 6 - currentPhotos.length;
    if (slotsLeft <= 0) return;
    const files = Array.from(fileList).slice(0, slotsLeft);
    const added = [];
    for (const file of files) {
      try {
        const dataUrl = await compressImageFile(file);
        added.push(dataUrl);
      } catch {
        // Skip invalid files
      }
    }
    if (added.length > 0) {
      onUpdate([...currentPhotos, ...added]);
    }
  }

  function wirePhotoUploader(dropzone, input, btn, getPhotos, setPhotos, gridEl) {
    btn.addEventListener('click', () => input.click());
    input.addEventListener('change', () => {
      if (input.files && input.files.length > 0) {
        handlePhotoFiles(input.files, getPhotos(), setPhotos);
        input.value = '';
      }
    });
    dropzone.addEventListener('dragover', (e) => {
      e.preventDefault();
      dropzone.classList.add('is-dragover');
    });
    dropzone.addEventListener('dragleave', () => dropzone.classList.remove('is-dragover'));
    dropzone.addEventListener('drop', (e) => {
      e.preventDefault();
      dropzone.classList.remove('is-dragover');
      if (e.dataTransfer?.files?.length) {
        handlePhotoFiles(e.dataTransfer.files, getPhotos(), setPhotos);
      }
    });
    renderPhotoGrid(gridEl, getPhotos(), setPhotos);
  }

  function updateSignUpPhotos(next) {
    signUpPhotos = next;
    renderPhotoGrid(signUpPhotoGrid, signUpPhotos, updateSignUpPhotos);
  }

  wirePhotoUploader(
    signUpDropzone,
    signUpPhotoInput,
    signUpUploadBtn,
    () => signUpPhotos,
    updateSignUpPhotos,
    signUpPhotoGrid
  );

  // Sign Up Submission (@vit.edu strictly enforced)
  signUpForm.addEventListener('submit', (e) => {
    e.preventDefault();
    hideBanner(signUpBanner);

    const name = document.getElementById('signUpName').value.trim();
    const email = document.getElementById('signUpEmail').value.trim().toLowerCase();
    const password = document.getElementById('signUpPassword').value;
    const gender = document.getElementById('signUpGender').value;
    const campus = document.getElementById('signUpCampus').value;
    const year = Number(document.getElementById('signUpYear').value);
    const branch = document.getElementById('signUpBranch').value.trim();

    if (!isValidVitEmail(email)) {
      const emailEl = document.getElementById('signUpEmail');
      emailEl.setAttribute('aria-invalid', 'true');
      linkError(emailEl, true);
      showBanner(signUpBanner, 'Access restricted: Only @vit.edu (VIT Pune) email addresses can sign up.');
      emailEl.focus();
      return;
    }

    if (!signUpForm.checkValidity()) {
      signUpForm.reportValidity();
      return;
    }

    const accounts = loadAccounts();
    if (accounts[email]) {
      showBanner(signUpBanner, 'An account with this @vit.edu email already exists. Please Sign In.');
      return;
    }

    accounts[email] = {
      name,
      email,
      password,
      gender,
      campus,
      year,
      branch,
      photos: [...signUpPhotos],
    };
    saveAccounts(accounts);
    setSession(email);
    signUpPhotos = [];
    signUpForm.reset();
    renderPhotoGrid(signUpPhotoGrid, [], () => {});
    enterApp();
  });

  // Sign In Submission (@vit.edu strictly enforced)
  signInForm.addEventListener('submit', (e) => {
    e.preventDefault();
    hideBanner(signInBanner);

    const email = document.getElementById('signInEmail').value.trim().toLowerCase();
    const password = document.getElementById('signInPassword').value;

    if (!isValidVitEmail(email)) {
      const emailEl = document.getElementById('signInEmail');
      emailEl.setAttribute('aria-invalid', 'true');
      linkError(emailEl, true);
      showBanner(signInBanner, 'Access restricted: Only @vit.edu (VIT Pune) email addresses are permitted.');
      emailEl.focus();
      return;
    }

    if (!signInForm.checkValidity()) {
      signInForm.reportValidity();
      return;
    }

    const accounts = loadAccounts();
    const account = accounts[email];
    if (!account) {
      showBanner(signInBanner, 'No account found for this @vit.edu email. Switch to Sign Up to create one.');
      return;
    }
    if (account.password !== password) {
      showBanner(signInBanner, 'Incorrect password. Please try again.');
      return;
    }

    setSession(email);
    signInForm.reset();
    enterApp();
  });

  function updateAccountHeader() {
    const user = getCurrentUser();
    if (!user) return;
    topbarUserName.textContent = user.name.split(' ')[0];
    if (user.photos && user.photos.length > 0) {
      topbarAvatar.innerHTML = `<img src="${user.photos[0]}" alt="${user.name}">`;
    } else {
      topbarAvatar.textContent = user.name
        .split(' ')
        .map((w) => w[0])
        .join('')
        .slice(0, 2)
        .toUpperCase();
    }
  }

  function renderAccountModalPhotos() {
    const user = getCurrentUser();
    if (!user) return;

    accountSummary.innerHTML = `
      <strong>${user.name}</strong>
      <span>${user.email} · ${GENDER_LABELS[user.gender] || 'Not set'} · ${CAMPUS_LABELS[user.campus] || user.campus} · ${user.branch} (${user.year})</span>
    `;
    if (accountGenderSelect && user.gender) {
      accountGenderSelect.value = user.gender;
    }

    const setAccountPhotos = (next) => {
      const accounts = loadAccounts();
      if (!accounts[user.email]) return;
      accounts[user.email].photos = next;
      saveAccounts(accounts);
      renderAccountModalPhotos();
      updateAccountHeader();
    };

    renderPhotoGrid(accountPhotoGrid, user.photos || [], setAccountPhotos);
  }

  wirePhotoUploader(
    accountDropzone,
    accountPhotoInput,
    accountUploadBtn,
    () => (getCurrentUser()?.photos || []),
    (next) => {
      const user = getCurrentUser();
      if (!user) return;
      const accounts = loadAccounts();
      accounts[user.email].photos = next;
      saveAccounts(accounts);
      renderAccountModalPhotos();
      updateAccountHeader();
    },
    accountPhotoGrid
  );

  accountBtn.addEventListener('click', () => {
    renderAccountModalPhotos();
    accountModal.showModal();
  });

  closeAccountModalBtn.addEventListener('click', () => accountModal.close());

  if (accountGenderSelect) {
    accountGenderSelect.addEventListener('change', () => {
      const user = getCurrentUser();
      if (!user) return;
      const accounts = loadAccounts();
      accounts[user.email].gender = accountGenderSelect.value;
      saveAccounts(accounts);
      renderAccountModalPhotos();
      if (state.activeView === 'match') renderDeck();
      if (state.activeView === 'scroll') renderScrollFeed();
    });
  }

  signOutBtn.addEventListener('click', () => {
    accountModal.close();
    setSession(null);
    appShell.hidden = true;
    authGate.hidden = false;
    setAuthMode('signin');
  });

  function enterApp() {
    const user = getCurrentUser();
    if (!user || !isValidVitEmail(user.email)) {
      authGate.hidden = false;
      appShell.hidden = true;
      return;
    }
    authGate.hidden = true;
    appShell.hidden = false;
    updateAccountHeader();
    updateUnreadBadge();
    switchView(state.activeView || 'match');
  }

  // Boot
  enterApp();
})();
