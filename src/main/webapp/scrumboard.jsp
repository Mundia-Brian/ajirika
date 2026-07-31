<%@ page contentType="text/html;charset=UTF-8" language="java" %>
    <!DOCTYPE html>
    <html lang="en" class="h-full">

    <head>
        <meta charset="utf-8" />
        <title>Scrum Board - Project Ajirika</title>
        <meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no">

        <!-- Google Font: Open Sans -->
        <link href="https://fonts.googleapis.com/css?family=Open+Sans:400,300,600,700&subset=all" rel="stylesheet"
            type="text/css" />
        <!-- Font Awesome Icons -->
        <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css" />
        <!-- Tailwind CSS CDN -->
        <script src="https://cdn.tailwindcss.com"></script>
        <!-- Custom Style Sheet -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">

        <style type="text/css">
            body * {
                font-family: "Open Sans", sans-serif;
            }

            .scrum-column {
                background-color: #f8fafc;
                border-radius: 16px;
                box-shadow: inset 0 2px 4px 0 rgba(0, 0, 0, 0.03);
                border: 1px solid #e2e8f0;
            }

            .scrum-card {
                background: white;
                border-radius: 12px;
                box-shadow: 0 2px 4px rgba(0, 0, 0, 0.03);
                border: 1px solid #e2e8f0;
                transition: all 0.2s ease;
            }

            .scrum-card:hover {
                box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
                transform: translateY(-2px);
            }

            /* Color tag selection dot highlight */
            .color-dot-btn.active {
                border-color: #1e293b !important;
                transform: scale(1.1);
            }
        </style>
    </head>

    <body class="bg-[#f0f9ff] flex flex-col min-h-screen">

        <!-- Header Include -->
        <jsp:include page="/includes/header.jsp" />

        <!-- Main Workspace Container -->
        <main class="flex-grow max-w-[1600px] w-full mx-auto px-4 md:px-6 py-6 mt-28 mb-10 animate-fade-in-up">

            <!-- Board Header Dashboard Section -->
            <div class="flex flex-col md:flex-row justify-between items-start md:items-center mb-8 gap-4">
                <div>
                    <span
                        class="text-xs font-semibold uppercase tracking-wider text-blue-600 bg-blue-50 px-2.5 py-1 rounded-full">Agile
                        Workspace</span>
                    <h1 class="text-3xl font-extrabold text-slate-800 mt-2 flex items-center gap-2">
                        <i class="fa-solid fa-person-running text-blue-600"></i> Scrum Board
                    </h1>
                    <p class="text-slate-500 text-sm mt-1">Manage, prioritize, and track your tasks across seven
                        distinct stages.</p>
                </div>

                <div class="flex items-center gap-3">
                    <div
                        class="text-sm bg-white px-4 py-2 rounded-xl shadow-sm border border-slate-100 flex items-center gap-2 text-slate-600">
                        <i class="fa-solid fa-circle-info text-blue-500"></i>
                        <span>Drag cards between columns to update status</span>
                    </div>
                </div>
            </div>

            <!-- Scrum Board Lanes (Scroll Container) -->
            <div class="flex overflow-x-auto gap-5 pb-8 snap-x scrollbar-thin scrollbar-thumb-slate-200">

                <!-- 1. Product Backlog -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-slate-400"
                    data-category="Product Backlog">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-slate-400"></span>
                            <h2 class="font-bold text-slate-700 text-sm">Product Backlog</h2>
                            <span
                                class="card-count text-xs bg-slate-100 text-slate-500 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 2. Sprint Backlog -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-purple-500"
                    data-category="Sprint Backlog">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-purple-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">Sprint Backlog</h2>
                            <span
                                class="card-count text-xs bg-purple-50 text-purple-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 3. To Do -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-amber-500"
                    data-category="To Do">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-amber-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">To Do</h2>
                            <span
                                class="card-count text-xs bg-amber-50 text-amber-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 4. In Progress -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-blue-500"
                    data-category="In Progress">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-blue-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">In Progress</h2>
                            <span
                                class="card-count text-xs bg-blue-50 text-blue-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 5. Review -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-pink-500"
                    data-category="Review">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-pink-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">Review</h2>
                            <span
                                class="card-count text-xs bg-pink-50 text-pink-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 6. Done -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-green-500"
                    data-category="Done">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-green-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">Done</h2>
                            <span
                                class="card-count text-xs bg-green-50 text-green-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

                <!-- 7. Impediments -->
                <div class="scrum-column flex-shrink-0 w-80 min-h-[500px] flex flex-col snap-start border-t-4 border-red-500"
                    data-category="Impediments">
                    <div class="p-4 flex items-center justify-between border-b border-slate-100">
                        <div class="flex items-center gap-2">
                            <span class="w-2.5 h-2.5 rounded-full bg-red-500"></span>
                            <h2 class="font-bold text-slate-700 text-sm">Impediments</h2>
                            <span
                                class="card-count text-xs bg-red-50 text-red-600 font-bold px-2 py-0.5 rounded-full">0</span>
                        </div>
                        <button class="add-card-btn text-slate-400 hover:text-blue-600 transition-colors"
                            title="Add Card">
                            <i class="fa-solid fa-circle-plus text-lg"></i>
                        </button>
                    </div>
                    <div class="cards-container p-3 flex-grow overflow-y-auto space-y-3">
                        <!-- Cards list -->
                    </div>
                </div>

            </div>

        </main>

        <!-- Dialog for Create/Edit Card) -->
        <div id="cardModal"
            class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm hidden">
            <div class="bg-white w-full max-w-lg rounded-2xl shadow-xl overflow-hidden m-4 border border-slate-100">
                <!-- Modal Header -->
                <div class="px-6 py-4 bg-slate-50 border-b border-slate-100 flex items-center justify-between">
                    <h3 id="modalTitle" class="font-extrabold text-slate-800 text-lg">New Card</h3>
                    <button id="modalCloseBtn" type="button"
                        class="text-slate-400 hover:text-slate-600 transition-colors">
                        <i class="fa-solid fa-xmark text-lg"></i>
                    </button>
                </div>

                <!-- Modal Body (Form) -->
                <form id="cardForm" class="p-6 space-y-4">
                    <input type="hidden" name="card_id" id="formCardId">

                    <div>
                        <label class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Column /
                            Stage</label>
                        <select name="category" id="formCategory"
                            class="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-slate-700 bg-white">
                            <option value="Product Backlog">Product Backlog</option>
                            <option value="Sprint Backlog">Sprint Backlog</option>
                            <option value="To Do">To Do</option>
                            <option value="In Progress">In Progress</option>
                            <option value="Review">Review</option>
                            <option value="Done">Done</option>
                            <option value="Impediments">Impediments</option>
                        </select>
                    </div>

                    <div>
                        <label class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Note Content
                            (Title)</label>
                        <input type="text" name="title" id="formTitle" required placeholder="What needs to be done?"
                            class="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-slate-700">
                    </div>

                    <div>
                        <label class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Additional
                            Details</label>
                        <textarea name="description" id="formDescription" rows="4"
                            placeholder="Provide more details about the task..."
                            class="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-slate-700"></textarea>
                    </div>

                    <div class="grid grid-cols-2 gap-4">
                        <div>
                            <label
                                class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Priority</label>
                            <select name="priority" id="formPriority"
                                class="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-slate-700 bg-white">
                                <option value="Low">Low</option>
                                <option value="Medium" selected>Medium</option>
                                <option value="High">High</option>
                            </select>
                        </div>
                        <div>
                            <label
                                class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Assignee</label>
                            <input type="text" name="assignee" id="formAssignee" placeholder="Assignee name"
                                class="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-slate-700">
                        </div>
                    </div>

                    <div>
                        <label class="block text-xs font-bold text-slate-500 uppercase tracking-wider mb-2">Select Label
                            (Color Tag)</label>
                        <input type="hidden" name="color_label" id="formColorLabel" value="blue">
                        <div class="flex items-center gap-3 mt-1.5" id="colorDotsContainer">
                            <button type="button" data-color="blue"
                                class="color-dot-btn w-8 h-8 rounded-full bg-blue-500 border-2 border-slate-300 transition-all outline-none focus:outline-none active"></button>
                            <button type="button" data-color="green"
                                class="color-dot-btn w-8 h-8 rounded-full bg-green-500 border-2 border-transparent transition-all outline-none focus:outline-none"></button>
                            <button type="button" data-color="yellow"
                                class="color-dot-btn w-8 h-8 rounded-full bg-yellow-500 border-2 border-transparent transition-all outline-none focus:outline-none"></button>
                            <button type="button" data-color="red"
                                class="color-dot-btn w-8 h-8 rounded-full bg-red-500 border-2 border-transparent transition-all outline-none focus:outline-none"></button>
                            <button type="button" data-color="grey"
                                class="color-dot-btn w-8 h-8 rounded-full bg-gray-500 border-2 border-transparent transition-all outline-none focus:outline-none"></button>
                        </div>
                    </div>

                    <div class="flex justify-end gap-3 pt-4 border-t border-slate-100 mt-6">
                        <button type="button" id="modalCancelBtn"
                            class="px-5 py-2.5 rounded-xl border border-slate-200 text-slate-500 font-semibold text-sm hover:bg-slate-50 transition-colors">
                            Cancel
                        </button>
                        <button type="submit" id="modalSubmitBtn"
                            class="btn-shimmer text-white px-6 py-2.5 rounded-xl font-semibold text-sm">
                            Create Card
                        </button>
                    </div>
                </form>
            </div>
        </div>

        <!-- Footer Include -->
        <jsp:include page="/includes/footer.jsp" />

        <!-- JS Context Variables & Scripts -->
        <script type="text/javascript">
            window.CTX = "<%= request.getContextPath() %>";
        </script>
        <script src="${pageContext.request.contextPath}/javascript/scrumboard.js" type="text/javascript"></script>

    </body>

    </html>