"use strict";
// The site works without this file. It only asks before deleting and saves a click on the day pickers.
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
const phone = window.matchMedia("(max-width: 60rem)");
const fitMenu = () => menu?.toggleAttribute("open", !phone.matches);
phone.addEventListener("change", fitMenu);
fitMenu();
if (location.hash === "#form") {
    document.getElementById("form")?.setAttribute("open", "");
}
