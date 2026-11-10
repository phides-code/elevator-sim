type Direction = "UP" | "DOWN" | "OFF";
type DoorStatus = "DOORS_OPEN" | "DOORS_SHUT";

interface PersonSnapshot {
    name: string;
    destination: string;
    arrived: boolean;
}

interface FloorSnapshot {
    number: string;
    upPressed: boolean;
    downPressed: boolean;
    people: PersonSnapshot[];
}

interface CarSnapshot {
    id: number;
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
}

const buildingEl = document.getElementById("building");
if (!(buildingEl instanceof HTMLElement)) {
    throw new Error("Missing #building");
}
const building: HTMLElement = buildingEl;

function arrow(direction: Direction): string {
    if (direction === "UP") return "↑";
    if (direction === "DOWN") return "↓";
    return "·";
}

function doors(status: DoorStatus): string {
    return status === "DOORS_OPEN" ? "open" : "shut";
}

function personLabel(person: PersonSnapshot): string {
    const cls = person.arrived ? "person arrived" : "person";
    return `<span class="${cls}">${person.name}→${person.destination}</span>`;
}

function cabinButtons(car: CarSnapshot, floors: FloorSnapshot[]): string {
    return floors
        .map((floor) => {
            const lit = car.cabinButtons.includes(floor.number);
            return `<button type="button" data-cabin="${car.id}" data-floor="${floor.number}" class="${lit ? "lit" : ""}">${floor.number}</button>`;
        })
        .join(" ");
}

function render(state: BuildingSnapshot): string {
    return state.floors
        .map((floor) => {
            const carsHere = state.cars.filter((car) => car.floor === floor.number);
            const people = floor.people.map(personLabel).join(" ") || "—";
            const cars = carsHere
                .map(
                    (car) => `
            <div class="car">
              <div>#${car.id} ${doors(car.doors)} ${arrow(car.direction)}</div>
              <div>${car.people.map(personLabel).join(" ") || "—"}</div>
              <div class="cabin">${cabinButtons(car, state.floors)}</div>
            </div>`
                )
                .join("");
            return `
            <div class="floor" data-floor="${floor.number}">
              <div class="floor-number">${floor.number}</div>
              <div class="hall">
                <button type="button" data-hall="UP" data-floor="${floor.number}" class="${floor.upPressed ? "lit" : ""}">Up</button>
                <button type="button" data-hall="DOWN" data-floor="${floor.number}" class="${floor.downPressed ? "lit" : ""}">Down</button>
              </div>
              <div class="people">${people}</div>
              <div class="cars">${cars || ""}</div>
            </div>`;
        })
        .join("");
}

async function refresh(): Promise<void> {
    const response = await fetch("/state");
    const state = (await response.json()) as BuildingSnapshot;
    building.innerHTML = render(state);
}

async function postJson(path: string, body: object): Promise<void> {
    await fetch(path, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
    });
    await refresh();
}

const addPersonForm = document.getElementById("add-person");
if (!(addPersonForm instanceof HTMLFormElement)) {
    throw new Error("Missing #add-person");
}

addPersonForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const data = new FormData(addPersonForm);
    await postJson("/people", {
        name: String(data.get("name") ?? ""),
        start: String(data.get("start") ?? ""),
        destination: String(data.get("destination") ?? ""),
    });
    addPersonForm.reset();
});

building.addEventListener("click", async (event) => {
    const target = event.target;
    if (!(target instanceof Element)) {
        return;
    }
    const hall = target.closest("[data-hall]");
    if (hall instanceof HTMLElement) {
        await postJson("/hall", {
            floor: hall.dataset.floor,
            direction: hall.dataset.hall,
        });
        return;
    }
    const cabin = target.closest("[data-cabin]");
    if (cabin instanceof HTMLElement) {
        await postJson("/cabin", {
            elevator: Number(cabin.dataset.cabin),
            floor: cabin.dataset.floor,
        });
    }
});

setInterval(() => {
    void refresh();
}, 500);
void refresh();
