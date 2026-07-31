document.addEventListener("DOMContentLoaded", function () {
    const cardModal = document.getElementById("cardModal");
    const cardForm = document.getElementById("cardForm");
    const modalTitle = document.getElementById("modalTitle");
    const modalSubmitBtn = document.getElementById("modalSubmitBtn");
    const modalCloseBtn = document.getElementById("modalCloseBtn");
    const modalCancelBtn = document.getElementById("modalCancelBtn");

    const formCardId = document.getElementById("formCardId");
    const formCategory = document.getElementById("formCategory");
    const formTitle = document.getElementById("formTitle");
    const formDescription = document.getElementById("formDescription");
    const formPriority = document.getElementById("formPriority");
    const formAssignee = document.getElementById("formAssignee");
    const formColorLabel = document.getElementById("formColorLabel");
    const colorDots = document.querySelectorAll(".color-dot-btn");

    let allCards = [];

    function escapeHtml(value) {
        return String(value == null ? '' : value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function getPriorityClass(priority) {
        switch (priority) {
            case 'High':
                return 'bg-red-50 text-red-600 border border-red-100';
            case 'Low':
                return 'bg-slate-50 text-slate-600 border border-slate-100';
            case 'Medium':
            default:
                return 'bg-blue-50 text-blue-600 border border-blue-100';
        }
    }

    function getColorClass(color) {
        switch (color) {
            case 'green': return 'bg-green-500';
            case 'yellow': return 'bg-yellow-500';
            case 'red': return 'bg-red-500';
            case 'grey': return 'bg-gray-500';
            case 'blue':
            default:
                return 'bg-blue-500';
        }
    }

    // Fetch and render cards
    async function loadCards() {
        try {
            const res = await fetch(`${window.CTX}/scrumboard?action=list`);
            if (!res.ok) throw new Error("Failed to fetch cards");
            allCards = await res.json();
            renderBoard();
        } catch (err) {
            console.error("Error loading cards:", err);
            alert("Error loading scrum board cards.");
        }
    }

    function renderBoard() {
        const columns = document.querySelectorAll(".scrum-column");
        columns.forEach(col => {
            const container = col.querySelector(".cards-container");
            container.innerHTML = "";
            const countBadge = col.querySelector(".card-count");
            countBadge.textContent = "0";
        });

        const counts = {};

        allCards.forEach(card => {
            const col = document.querySelector(`.scrum-column[data-category="${card.category}"]`);
            if (col) {
                const container = col.querySelector(".cards-container");
                const cardEl = createCardElement(card);
                container.appendChild(cardEl);

                counts[card.category] = (counts[card.category] || 0) + 1;
            }
        });

        columns.forEach(col => {
            const cat = col.getAttribute("data-category");
            const countBadge = col.querySelector(".card-count");
            countBadge.textContent = counts[cat] || "0";
        });
    }

    function createCardElement(card) {
        const cardEl = document.createElement("div");
        cardEl.className = "scrum-card p-4 relative cursor-grab active:cursor-grabbing";
        cardEl.setAttribute("draggable", "true");
        cardEl.setAttribute("data-card-id", card.card_id);

        const priorityClass = getPriorityClass(card.priority);
        const colorClass = getColorClass(card.color_label);

        cardEl.innerHTML = `
            <div class="flex justify-between items-start mb-2">
                <span class="w-3 h-3 rounded-full ${colorClass}" title="Label: ${card.color_label}"></span>
                <span class="text-[10px] font-bold uppercase px-2 py-0.5 rounded-full ${priorityClass}">
                    ${card.priority}
                </span>
            </div>
            <h4 class="font-bold text-slate-800 text-sm mb-1 leading-snug pr-6">${escapeHtml(card.title)}</h4>
            <p class="text-slate-500 text-xs mb-3 whitespace-pre-line line-clamp-3">${escapeHtml(card.description || '')}</p>
            <div class="flex items-center justify-between mt-4 pt-3 border-t border-slate-100">
                <div class="flex items-center gap-1.5 text-slate-500 text-xs">
                    <i class="fa-regular fa-user text-[10px]"></i>
                    <span class="font-medium truncate max-w-[120px]">${escapeHtml(card.assignee || 'Unassigned')}</span>
                </div>
                <div class="flex items-center gap-2.5">
                    <button class="edit-card-btn text-slate-400 hover:text-blue-600 transition-colors text-xs" title="Edit Card">
                        <i class="fa-solid fa-pencil"></i>
                    </button>
                    <button class="delete-card-btn text-slate-400 hover:text-red-600 transition-colors text-xs" title="Delete Card">
                        <i class="fa-solid fa-trash-can"></i>
                    </button>
                </div>
            </div>
        `;

        cardEl.querySelector(".edit-card-btn").addEventListener("click", () => openEditModal(card));
        cardEl.querySelector(".delete-card-btn").addEventListener("click", () => deleteCard(card.card_id));
        cardEl.addEventListener("dragstart", (e) => {
            e.dataTransfer.setData("text/plain", card.card_id);
            cardEl.classList.add("opacity-50");
        });

        cardEl.addEventListener("dragend", () => {
            cardEl.classList.remove("opacity-50");
        });

        return cardEl;
    }

    function showModal(title, submitText) {

        if (!cardModal) {
            console.error("cardModal not found");
            return;
        }

        modalTitle.textContent = title;
        modalSubmitBtn.textContent = submitText;

        cardModal.classList.remove("hidden");

        console.log("Modal opened");
    }
    function hideModal() {

        if (!cardModal) return;

        cardModal.classList.add("hidden");

        if (cardForm)
            cardForm.reset();

        formCardId.value = "";

        setActiveColorDot("blue");
    }

    function setActiveColorDot(color) {
        formColorLabel.value = color;
        colorDots.forEach(btn => {
            if (btn.getAttribute("data-color") === color) {
                btn.classList.add("active");
                btn.classList.add("ring-2", "ring-offset-2", "ring-slate-400");
            } else {
                btn.classList.remove("active");
                btn.classList.remove("ring-2", "ring-offset-2", "ring-slate-400");
            }
        });
    }
    
    function openCreateModal(category) {
        hideModal();
        formCategory.value = category;
        showModal("New Card", "Create Card");
    }

    function openEditModal(card) {
        hideModal();
        formCardId.value = card.card_id;
        formCategory.value = card.category;
        formTitle.value = card.title;
        formDescription.value = card.description || "";
        formPriority.value = card.priority;
        formAssignee.value = card.assignee || "";
        setActiveColorDot(card.color_label || "blue");

        showModal("Edit Card", "Save Changes");
    }

    colorDots.forEach(btn => {
        btn.addEventListener("click", () => {
            const color = btn.getAttribute("data-color");
            setActiveColorDot(color);
        });
    });

    document.querySelectorAll(".add-card-btn").forEach((btn) => {

        btn.addEventListener("click", function (e) {
            e.preventDefault();
            e.stopPropagation();

            console.log("Add Card clicked");

            const column = this.closest(".scrum-column");

            if (!column) {
                console.error("Couldn't find scrum column.");
                return;
            }

            const category = column.dataset.category;

            console.log("Category:", category);

            openCreateModal(category);
        });

    });

    if (modalCloseBtn)
        modalCloseBtn.addEventListener("click", hideModal);

    if (modalCancelBtn)
        modalCancelBtn.addEventListener("click", hideModal);
    window.addEventListener("click", (e) => {
        if (e.target === cardModal) hideModal();
    });

    // Form Submission (Create or Edit)
    cardForm.addEventListener("submit", async function (e) {
        e.preventDefault();

        const cardId = formCardId.value;
        const isEdit = cardId !== "";
        const action = isEdit ? "update" : "create";

        const formData = new FormData(cardForm);
        const searchParams = new URLSearchParams(formData);
        searchParams.append("action", action);

        try {
            const res = await fetch(`${window.CTX}/scrumboard`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: searchParams.toString()
            });

            if (!res.ok) throw new Error("HTTP error " + res.status);

            const result = await res.json();
            if (result.success) {
                hideModal();
                loadCards();
            } else {
                alert("Error: " + (result.message || "Operation failed"));
            }
        } catch (err) {
            console.error("Error submitting card form:", err);
            alert("Error sending request to the server.");
        }
    });

    // Delete Card
    async function deleteCard(cardId) {
        if (!confirm("Are you sure you want to delete this card?")) return;

        try {
            const res = await fetch(`${window.CTX}/scrumboard`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: new URLSearchParams({
                    action: "delete",
                    card_id: cardId
                }).toString()
            });

            if (!res.ok) throw new Error("HTTP error " + res.status);

            const result = await res.json();
            if (result.success) {
                loadCards();
            } else {
                alert("Error: " + (result.message || "Failed to delete card"));
            }
        } catch (err) {
            console.error("Error deleting card:", err);
            alert("Error sending delete request to the server.");
        }
    }

    const columns = document.querySelectorAll(".scrum-column");
    columns.forEach(col => {
        const container = col.querySelector(".cards-container");

        container.addEventListener("dragover", (e) => {
            e.preventDefault();
            col.classList.add("bg-slate-100/80");
        });

        container.addEventListener("dragleave", () => {
            col.classList.remove("bg-slate-100/80");
        });

        container.addEventListener("drop", async (e) => {
            e.preventDefault();
            col.classList.remove("bg-slate-100/80");

            const cardId = e.dataTransfer.getData("text/plain");
            const newCategory = col.getAttribute("data-category");
            const cardEl = document.querySelector(`.scrum-card[data-card-id="${cardId}"]`);
            if (cardEl) {
                container.appendChild(cardEl);
            }

            try {
                const res = await fetch(`${window.CTX}/scrumboard`, {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/x-www-form-urlencoded"
                    },
                    body: new URLSearchParams({
                        action: "updateCategory",
                        card_id: cardId,
                        category: newCategory
                    }).toString()
                });

                if (!res.ok) throw new Error("HTTP error " + res.status);

                const result = await res.json();
                if (result.success) {
                    const card = allCards.find(c => String(c.card_id) === String(cardId));
                    if (card) {
                        card.category = newCategory;
                    }
                    renderBoard();
                } else {
                    alert("Error moving card: " + (result.message || "Operation failed"));
                    loadCards();
                }
            } catch (err) {
                console.error("Error saving card category move:", err);
                alert("Error saving status change to the server.");
                loadCards();
            }
        });
    });

    setActiveColorDot("blue");
    loadCards();
});
