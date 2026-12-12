(() => {
  const calculator = document.querySelector(".calc");
  if (calculator) {
    const mines = ["Slag Heap", "Rust Pit", "Wreck Yard", "Hull Graveyard", "Smelter Floor", "Intake Vent", "Coolant Line", "Turbine Shaft", "Core Bypass", "Meltdown Chamber", "Frost Locker", "Stasis Bay", "Rime Archive", "Cold Storage", "Cryo Core", "Breach Edge", "Vacuum Gap", "Debris Field", "Torn Plating", "Void Lip", "Slag Furnace", "Crucible", "Pour Line", "Forge Heart", "Core Foundry"];
    const grade = calculator.querySelector("#grade");
    const prestige = calculator.querySelector("#prestige");
    const update = () => {
      const g = Number(grade.value);
      const p = Number(prestige.value);
      const target = calculator.querySelector("#target");
      const cost = calculator.querySelector("#cost");
      if (!prestige.value || !prestige.validity.valid) {
        target.textContent = "Enter a prestige level from 0 to 100.";
        cost.textContent = "";
      } else if (g === 25) {
        target.textContent = "Core Foundry · Final grade";
        cost.textContent = p === 100 ? "Max prestige" : "Ready for prestige";
      } else {
        target.textContent = "Grade " + (g + 1) + " · " + mines[g];
        const credits = Math.round(4000 * Math.pow(1.45, g - 1) * (1 + 0.5 * p));
        cost.textContent = credits.toLocaleString("en-US") + " Credits";
      }
    };
    calculator.hidden = false;
    calculator.addEventListener("input", update);
    update();
  }

  const finder = document.querySelector(".finder");
  if (finder) {
    finder.hidden = false;
    const query = finder.querySelector("input");
    const groups = [...document.querySelectorAll("#command-list h2")].map(heading => {
      const content = [];
      for (let node = heading.nextElementSibling; node && node.tagName !== "H2"; node = node.nextElementSibling)
        content.push(node);
      const rows = content.flatMap(node => [...node.querySelectorAll("tbody tr")]);
      return {heading, content, rows};
    });
    const filter = () => {
      const terms = query.value.trim().toLowerCase().split(/\s+/);
      let matches = 0;
      for (const {heading, content, rows} of groups) {
        let hits = 0;
        for (const row of rows) {
          const text = (heading.textContent + " " + row.textContent).toLowerCase();
          row.hidden = !terms.every(term => text.includes(term));
          if (!row.hidden) hits++;
        }
        heading.hidden = !hits;
        content.forEach(node => node.hidden = !hits);
        matches += hits;
      }
      finder.querySelector("output").textContent = matches === 1 ? "1 command" : matches + " commands";
    };
    query.addEventListener("input", filter);
    filter();
  }

  const icon = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M16 1H4a2 2 0 0 0-2 2v14h2V3h12zm4 4H8a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zm0 16H8V7h12z"/></svg>';
  for (const code of document.querySelectorAll(".shortcuts code, #command-list td:first-child code:first-child")) {
    const command = code.textContent.split(" [")[0];
    if (!/^\/[a-z0-9]+(?: [a-z0-9]+)*$/i.test(command)) continue;
    const button = document.createElement("button");
    button.type = "button";
    button.className = "copy";
    button.title = "Copy " + command;
    button.setAttribute("aria-label", button.title);
    button.innerHTML = icon;
    button.addEventListener("click", async () => {
      try {
        if (navigator.clipboard) await navigator.clipboard.writeText(command);
        else {
          const field = document.createElement("textarea");
          field.value = command;
          field.style.position = "fixed";
          document.body.append(field);
          field.select();
          const ok = document.execCommand("copy");
          field.remove();
          if (!ok) throw Error();
        }
        button.textContent = "✓";
        button.setAttribute("aria-label", "Copied " + command);
      } catch {
        window.prompt("Copy this command", command);
      }
      setTimeout(() => {
        button.innerHTML = icon;
        button.setAttribute("aria-label", button.title);
      }, 1400);
    });
    if (finder) code.after(button);
    else code.parentNode.append(button);
  }
})();
