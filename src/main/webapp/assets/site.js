"use strict";
// The site works without this file. It only asks before deleting and saves some clicks.
document.addEventListener("submit", (event) => {
    const question = event.target.dataset.confirm;
    if (question && !window.confirm(question)) {
        event.preventDefault();
    }
});
document.querySelectorAll("form[data-autosubmit]").forEach((form) => {
    form.addEventListener("change", () => {
        if (form.checkValidity()) {
            form.submit();
        }
    });
});
document.documentElement.classList.add("script");
// On a phone the menu starts closed. Without JavaScript it is always open
const menu = document.querySelector(".menu");
const phone = window.matchMedia("(max-width: 62rem)");
const fitMenu = () => menu?.toggleAttribute("open", !phone.matches);
phone.addEventListener("change", fitMenu);
fitMenu();
if (location.hash === "#form") {
    document.getElementById("form")?.setAttribute("open", "");
}
// A narrow screen shows a part of the board. It starts with the hour of now
document.querySelectorAll(".board .now").forEach((hour) => {
    const box = hour.closest(".board-box");
    const middle = (part) => part.getBoundingClientRect().left + part.offsetWidth / 2;
    box.scrollBy({ left: middle(hour) - middle(box) });
});
document.querySelectorAll("[data-print]").forEach((button) => button.addEventListener("click", () => window.print()));
// A place on the board goes into the form without a new page, so what reception already typed stays
const plan = document.getElementById("plan");
document.querySelectorAll(".pick").forEach((pick) => {
    pick.addEventListener("click", (event) => {
        if (!plan) {
            return;
        }
        event.preventDefault();
        plan.elements.at.value = pick.dataset.at;
        plan.elements.roomId.value = pick.dataset.room;
        document.querySelector(".pick.chosen")?.classList.remove("chosen");
        pick.classList.add("chosen");
        plan.scrollIntoView({ block: "nearest" });
        plan.elements.price.focus({ preventScroll: true });
    });
});
