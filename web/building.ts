type Direction = 'UP' | 'DOWN' | 'OFF';
type DoorStatus = 'DOORS_OPEN' | 'DOORS_SHUT';
type ElevatorStatus = 'MOVING' | 'STOPPED' | 'IDLE';

interface PersonSnapshot {
    name: string;
    destination: string;
    arrived: boolean;
}

interface FloorSnapshot {
    number: string;
    hasUp: boolean;
    hasDown: boolean;
    upPressed: boolean;
    downPressed: boolean;
    indicator: Direction;
    people: PersonSnapshot[];
}

interface CarSnapshot {
    id: number;
    status: ElevatorStatus;
    floor: string;
    doors: DoorStatus;
    direction: Direction;
    nextStop: string | null;
    cabinButtons: string[];
    people: PersonSnapshot[];
}

interface BuildingSnapshot {
    floors: FloorSnapshot[];
    cars: CarSnapshot[];
    deliveredCount: number;
    spawning: boolean;
    maxActiveRiders: number;
}

const POLL_INTERVAL_MS = 1000;

const buildingEl = document.getElementById('building');
if (!(buildingEl instanceof HTMLElement)) {
    throw new Error('Missing #building');
}
const building: HTMLElement = buildingEl;

const toggleSpawnerEl = document.getElementById('toggle-spawner');
if (!(toggleSpawnerEl instanceof HTMLButtonElement)) {
    throw new Error('Missing #toggle-spawner');
}
const toggleSpawner: HTMLButtonElement = toggleSpawnerEl;

const activeCountEl = document.getElementById('active-count');
if (!(activeCountEl instanceof HTMLElement)) {
    throw new Error('Missing #active-count');
}
const activeCount: HTMLElement = activeCountEl;

const deliveredCountEl = document.getElementById('delivered-count');
if (!(deliveredCountEl instanceof HTMLElement)) {
    throw new Error('Missing #delivered-count');
}
const deliveredCount: HTMLElement = deliveredCountEl;

const placedCars = new Set<number>();
const carMarkupById = new Map<number, string>();
let lastFloorsMarkup = '';
let lastDockMarkup = '';
let inFlight: Promise<void> | null = null;
let needsRefresh = false;
let spawning = false;

function directionArrow(direction: Direction): string {
    if (direction === 'UP') return '▲';
    if (direction === 'DOWN') return '▼';
    return '';
}

const HTML_ESCAPES: Record<string, string> = {
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;',
};

function escapeHtml(text: string): string {
    return text.replace(/[&<>"']/g, (ch) => HTML_ESCAPES[ch]);
}

function personLabel(person: PersonSnapshot): string {
    const cls = person.arrived ? 'person arrived' : 'person';
    return `<span class="${cls}">${escapeHtml(person.name)}→${escapeHtml(person.destination)}</span>`;
}

function lanternClass(indicator: Direction): string {
    if (indicator === 'UP') return 'lantern on-up';
    if (indicator === 'DOWN') return 'lantern on-down';
    return 'lantern';
}

function visualFloorIndex(car: CarSnapshot, floors: FloorSnapshot[]): number {
    const currentIndex = floors.findIndex(
        (floor) => floor.number === car.floor,
    );
    if (currentIndex < 0) {
        return 0;
    }
    if (car.status === 'MOVING') {
        if (car.direction === 'UP') {
            return Math.max(0, currentIndex - 1);
        }
        if (car.direction === 'DOWN') {
            return Math.min(floors.length - 1, currentIndex + 1);
        }
    }
    return currentIndex;
}

function ensureShell(state: BuildingSnapshot): void {
    if (building.querySelector('.building-view')) {
        return;
    }
    building.innerHTML = `
      <div class="building-view">
        <div class="floor-stack"></div>
        <div class="shaft" aria-label="Elevator shaft"></div>
      </div>
      <div class="cabin-dock"></div>
    `;
    building.style.setProperty('--floor-count', String(state.floors.length));
    building.style.setProperty('--car-count', String(state.cars.length));
}

function hallButton(
    floorNumber: string,
    direction: 'UP' | 'DOWN',
    present: boolean,
    pressed: boolean,
): string {
    if (!present) {
        return '<span class="hall-btn-spacer" aria-hidden="true"></span>';
    }
    const arrow = direction === 'UP' ? '▲' : '▼';
    const label = direction === 'UP' ? 'Hall up' : 'Hall down';
    return `<button type="button" class="hall-btn ${pressed ? 'lit' : ''}" data-hall="${direction}" data-floor="${floorNumber}" aria-label="${label}" aria-pressed="${pressed}">${arrow}</button>`;
}

function renderFloors(state: BuildingSnapshot): void {
    const floorStack = building.querySelector('.floor-stack');
    if (!(floorStack instanceof HTMLElement)) {
        return;
    }
    const markup = state.floors
        .map((floor) => {
            const people = floor.people.map(personLabel).join(' ') || '—';
            const lantern = directionArrow(floor.indicator) || '·';
            return `
            <div class="floor" data-floor="${floor.number}">
              <div class="floor-number">${floor.number}</div>
              <div class="${lanternClass(floor.indicator)}" title="Hall direction indicator">${lantern}</div>
                            <div class="hall">
                ${hallButton(floor.number, 'UP', floor.hasUp, floor.upPressed)}
                ${hallButton(floor.number, 'DOWN', floor.hasDown, floor.downPressed)}
              </div>
              <div class="people">${people}</div>
            </div>`;
        })
        .join('');
    if (markup !== lastFloorsMarkup) {
        lastFloorsMarkup = markup;
        floorStack.innerHTML = markup;
    }
}

function renderCars(state: BuildingSnapshot): void {
    const shaft = building.querySelector('.shaft');
    if (!(shaft instanceof HTMLElement)) {
        return;
    }
    shaft.style.setProperty('--floor-count', String(state.floors.length));
    shaft.style.setProperty(
        '--car-count',
        String(Math.max(state.cars.length, 1)),
    );

    const seen = new Set<number>();
    state.cars.forEach((car, slot) => {
        seen.add(car.id);
        const targetIndex = String(visualFloorIndex(car, state.floors));
        const existing = shaft.querySelector(`[data-car-id="${car.id}"]`);
        let carEl: HTMLElement;
        if (existing instanceof HTMLElement) {
            carEl = existing;
        } else {
            carEl = document.createElement('div');
            carEl.className = 'car';
            carEl.dataset.carId = String(car.id);
            carEl.style.transition = 'none';
            shaft.appendChild(carEl);
            placedCars.delete(car.id);
            carMarkupById.delete(car.id);
        }

        carEl.style.setProperty('--slot', String(slot));
        if (carEl.dataset.visualIndex !== targetIndex) {
            carEl.dataset.visualIndex = targetIndex;
            carEl.style.setProperty('--floor-index', targetIndex);
        }
        carEl.classList.toggle('doors-open', car.doors === 'DOORS_OPEN');
        const travel = directionArrow(car.direction) || '·';
        const markup = `
          <div class="car-header">
            <span>#${car.id}</span>
            <span class="car-arrow">${travel}</span>
          </div>
          <div class="car-people">${car.people.map(personLabel).join(' ') || '—'}</div>
        `;
        if (carMarkupById.get(car.id) !== markup) {
            carMarkupById.set(car.id, markup);
            carEl.innerHTML = markup;
        }

        if (!placedCars.has(car.id)) {
            void carEl.offsetHeight;
            carEl.style.transition = '';
            placedCars.add(car.id);
        }
    });

    shaft.querySelectorAll('[data-car-id]').forEach((node) => {
        if (!(node instanceof HTMLElement)) {
            return;
        }
        const id = Number(node.dataset.carId);
        if (!seen.has(id)) {
            node.remove();
            placedCars.delete(id);
            carMarkupById.delete(id);
        }
    });
}

function renderCabinDock(state: BuildingSnapshot): void {
    const dock = building.querySelector('.cabin-dock');
    if (!(dock instanceof HTMLElement)) {
        return;
    }
    const floorNumbers = [...state.floors]
        .map((floor) => floor.number)
        .reverse();
    const markup = state.cars
        .map((car) => {
            const buttons = floorNumbers
                .map((floorNumber) => {
                    const lit = car.cabinButtons.includes(floorNumber);
                    return `<button type="button" class="cabin-btn ${lit ? 'lit' : ''}" data-cabin="${car.id}" data-floor="${floorNumber}" aria-label="Cabin ${car.id} floor ${floorNumber}" aria-pressed="${lit}">${floorNumber}</button>`;
                })
                .join('');
            return `
              <section class="cabin-panel" aria-label="Cabin panel ${car.id}">
                <h2>Car #${car.id}</h2>
                <div class="cabin-buttons">${buttons}</div>
              </section>`;
        })
        .join('');
    if (markup !== lastDockMarkup) {
        lastDockMarkup = markup;
        dock.innerHTML = markup;
    }
}

function countActiveRiders(state: BuildingSnapshot): number {
    const onFloors = state.floors.reduce(
        (sum, floor) =>
            sum + floor.people.filter((person) => !person.arrived).length,
        0,
    );
    const inCars = state.cars.reduce((sum, car) => sum + car.people.length, 0);
    return onFloors + inCars;
}

function renderControls(state: BuildingSnapshot): void {
    spawning = state.spawning;
    toggleSpawner.textContent = spawning ? 'Pause spawning' : 'Start spawning';
    toggleSpawner.setAttribute('aria-pressed', String(spawning));
    toggleSpawner.classList.toggle('running', spawning);
    activeCount.textContent = `${countActiveRiders(state)} / ${state.maxActiveRiders}`;
    deliveredCount.textContent = String(state.deliveredCount);
}

function sync(state: BuildingSnapshot): void {
    renderControls(state);
    ensureShell(state);
    renderFloors(state);
    renderCars(state);
    renderCabinDock(state);
}

async function refresh(): Promise<void> {
    if (inFlight) {
        needsRefresh = true;
        return inFlight;
    }
    inFlight = (async () => {
        try {
            do {
                needsRefresh = false;
                const response = await fetch('/state');
                if (response.status === 401) {
                    location.reload();
                    return;
                }
                if (!response.ok) {
                    return;
                }
                const state = (await response.json()) as BuildingSnapshot;
                sync(state);
            } while (needsRefresh);
        } finally {
            inFlight = null;
        }
    })();
    return inFlight;
}

async function postJson(path: string, body: object): Promise<void> {
    const response = await fetch(path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
    });
    if (response.status === 401) {
        location.reload();
        return;
    }
    await refresh();
}
toggleSpawner.addEventListener('click', async () => {
    await postJson('/spawner', { running: !spawning });
});

building.addEventListener('click', async (event) => {
    const target = event.target;
    if (!(target instanceof Element)) {
        return;
    }
    const hall = target.closest('[data-hall]');
    if (hall instanceof HTMLElement) {
        await postJson('/hall', {
            floor: hall.dataset.floor,
            direction: hall.dataset.hall,
        });
        return;
    }
    const cabin = target.closest('[data-cabin]');
    if (cabin instanceof HTMLElement) {
        await postJson('/cabin', {
            elevator: Number(cabin.dataset.cabin),
            floor: cabin.dataset.floor,
        });
    }
});

setInterval(() => {
    if (!document.hidden) {
        void refresh();
    }
}, POLL_INTERVAL_MS);

document.addEventListener('visibilitychange', () => {
    if (!document.hidden) {
        void refresh();
    }
});

void refresh();
