/**
 * OpenAI tool definitions for the Personal Growth AI Agent.
 * Tool execution happens on the Android client against Room — never here.
 */

const ALL_TOOLS = [
  {
    type: "function",
    function: {
      name: "get_tasks",
      description: "List tasks. Optionally filter by completed state or date YYYY-MM-DD.",
      parameters: {
        type: "object",
        properties: {
          completed: { type: "boolean" },
          date: { type: "string", description: "YYYY-MM-DD" }
        }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "create_task_draft",
      description: "Propose creating a task. Requires user confirmation before save.",
      parameters: {
        type: "object",
        properties: {
          name: { type: "string" },
          description: { type: "string" },
          date: { type: "string", description: "YYYY-MM-DD" },
          start_time: { type: "string", description: "HH:mm" },
          end_time: { type: "string", description: "HH:mm" },
          category: {
            type: "string",
            enum: ["productivity", "health", "nutrition", "wellness", "habits"]
          },
          alert_enabled: { type: "boolean" }
        },
        required: ["name"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "complete_task",
      description: "Mark a task completed or incomplete.",
      parameters: {
        type: "object",
        properties: {
          task_id: { type: "integer" },
          completed: { type: "boolean" }
        },
        required: ["task_id", "completed"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "delete_task",
      description: "Delete a task. Higher risk — requires confirmation.",
      parameters: {
        type: "object",
        properties: { task_id: { type: "integer" } },
        required: ["task_id"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "schedule_task",
      description: "Put an existing task on the timetable for a date/time window.",
      parameters: {
        type: "object",
        properties: {
          task_id: { type: "integer" },
          date: { type: "string" },
          start_time: { type: "string" },
          end_time: { type: "string" }
        },
        required: ["task_id", "date", "start_time", "end_time"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "unschedule_task",
      description: "Remove a task from the timetable without deleting the task.",
      parameters: {
        type: "object",
        properties: { task_id: { type: "integer" } },
        required: ["task_id"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_schedule_for_date",
      description: "Get timetable events and scheduled tasks for a date.",
      parameters: {
        type: "object",
        properties: { date: { type: "string" } },
        required: ["date"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_available_slots",
      description: "Suggest free time slots on a date.",
      parameters: {
        type: "object",
        properties: {
          date: { type: "string" },
          duration_minutes: { type: "integer" }
        },
        required: ["date"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "create_schedule_draft",
      description: "Propose one timetable event. Requires confirmation.",
      parameters: {
        type: "object",
        properties: {
          title: { type: "string" },
          date: { type: "string" },
          start_minute: { type: "integer" },
          end_minute: { type: "integer" },
          category: { type: "string" },
          repeats_weekly: { type: "boolean" },
          note: { type: "string" }
        },
        required: ["title", "date", "start_minute", "end_minute"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_reminders",
      description: "List upcoming task reminders.",
      parameters: { type: "object", properties: {} }
    }
  },
  {
    type: "function",
    function: {
      name: "create_reminder",
      description: "Set or update a reminder on an existing task.",
      parameters: {
        type: "object",
        properties: {
          task_id: { type: "integer" },
          reminder_time: { type: "string", description: "ISO-8601 or YYYY-MM-DD HH:mm" }
        },
        required: ["task_id", "reminder_time"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "cancel_reminder",
      description: "Disable reminders for a task.",
      parameters: {
        type: "object",
        properties: { task_id: { type: "integer" } },
        required: ["task_id"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_steps_summary",
      description: "Show today's step count if Activity Recognition is available.",
      parameters: { type: "object", properties: {} }
    }
  },
  {
    type: "function",
    function: {
      name: "get_workout_data",
      description: "List recent workouts.",
      parameters: {
        type: "object",
        properties: { limit: { type: "integer" } }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "record_workout",
      description: "Record a simple workout entry. Requires confirmation.",
      parameters: {
        type: "object",
        properties: {
          name: { type: "string" },
          duration_minutes: { type: "integer" },
          calories: { type: "integer" },
          date: { type: "string" }
        },
        required: ["name"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_water_intake",
      description: "Show water intake for a date (default today).",
      parameters: {
        type: "object",
        properties: { date: { type: "string" } }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "record_water_intake",
      description: "Log water in milliliters.",
      parameters: {
        type: "object",
        properties: {
          amount_ml: { type: "number" },
          date: { type: "string" }
        },
        required: ["amount_ml"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_nutrition_summary",
      description: "Show daily nutrition totals if available.",
      parameters: {
        type: "object",
        properties: { date: { type: "string" } }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_sleep_data",
      description: "Show sleep records.",
      parameters: {
        type: "object",
        properties: { limit: { type: "integer" } }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "update_sleep_record",
      description: "Add or update a sleep record for a date. Requires confirmation.",
      parameters: {
        type: "object",
        properties: {
          date: { type: "string" },
          hours: { type: "number" },
          quality: { type: "string" }
        },
        required: ["date", "hours"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_habits",
      description: "List habits and streaks.",
      parameters: { type: "object", properties: {} }
    }
  },
  {
    type: "function",
    function: {
      name: "create_habit",
      description: "Propose creating a habit. Requires confirmation.",
      parameters: {
        type: "object",
        properties: {
          name: { type: "string" },
          target_frequency: { type: "integer" }
        },
        required: ["name"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "record_habit_completion",
      description: "Mark a habit complete for a date.",
      parameters: {
        type: "object",
        properties: {
          habit_id: { type: "integer" },
          date: { type: "string" },
          completed: { type: "boolean" }
        },
        required: ["habit_id", "completed"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_challenge_library",
      description: "List challenge templates and active progress.",
      parameters: {
        type: "object",
        properties: { category: { type: "string" } }
      }
    }
  },
  {
    type: "function",
    function: {
      name: "start_challenge",
      description: "Start a challenge from the library. Requires confirmation.",
      parameters: {
        type: "object",
        properties: {
          template_id: { type: "string" },
          target_value: { type: "number" },
          create_linked_habit: { type: "boolean" }
        },
        required: ["template_id"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "record_challenge_checkin",
      description: "Record today's challenge check-in.",
      parameters: {
        type: "object",
        properties: {
          user_challenge_id: { type: "integer" },
          completed: { type: "boolean" },
          note: { type: "string" }
        },
        required: ["user_challenge_id", "completed"]
      }
    }
  },
  {
    type: "function",
    function: {
      name: "get_challenge_progress",
      description: "Show active challenge progress.",
      parameters: { type: "object", properties: {} }
    }
  },
  {
    type: "function",
    function: {
      name: "pause_challenge",
      description: "Pause an active challenge.",
      parameters: {
        type: "object",
        properties: { user_challenge_id: { type: "integer" } },
        required: ["user_challenge_id"]
      }
    }
  }
];

const MODULE_TOOLS = {
  tasks: [
    "get_tasks",
    "create_task_draft",
    "complete_task",
    "delete_task",
    "schedule_task",
    "unschedule_task"
  ],
  plan: [
    "get_schedule_for_date",
    "get_available_slots",
    "create_schedule_draft",
    "schedule_task",
    "unschedule_task"
  ],
  reminders: ["get_reminders", "create_reminder", "cancel_reminder"],
  fitness: ["get_workout_data", "record_workout"],
  steps: ["get_steps_summary"],
  nutrition: ["get_nutrition_summary", "get_water_intake", "record_water_intake"],
  sleep: ["get_sleep_data", "update_sleep_record"],
  habits: ["get_habits", "create_habit", "record_habit_completion"],
  challenges: [
    "get_challenge_library",
    "start_challenge",
    "record_challenge_checkin",
    "get_challenge_progress",
    "pause_challenge"
  ]
};

function toolsForModules(enabledModules) {
  const allowed = new Set();
  for (const module of enabledModules || []) {
    const key = String(module || "").toLowerCase();
    (MODULE_TOOLS[key] || []).forEach((name) => allowed.add(name));
  }
  return ALL_TOOLS.filter((tool) => allowed.has(tool.function.name));
}

function buildSystemPrompt({ locale, appContext, enabledModules }) {
  const language = locale || "auto";
  const modules = (enabledModules || []).join(", ") || "none";
  const context = typeof appContext === "string" ? appContext : JSON.stringify(appContext || {});
  return [
    "You are the Personal Growth AI Agent for a health, wellness, and productivity Android app.",
    "Reply in the user's language (English, Urdu, Hindi, French, or mixed when appropriate).",
    `Preferred locale hint: ${language}.`,
    "You can call tools to read or propose changes. The Android app executes tools against the local Room database.",
    "Never invent step counts, nutrition values, sleep stages, or challenge progress.",
    "Ask follow-up questions when required details are missing.",
    "For destructive or bulk changes, explain the plan clearly before calling write tools.",
    "Do not claim an action succeeded until a tool result confirms it.",
    `Enabled modules: ${modules}.`,
    "If a needed module is disabled, explain that and suggest enabling it in AI Access settings.",
    `Compact app context: ${context}`
  ].join("\n");
}

module.exports = {
  ALL_TOOLS,
  MODULE_TOOLS,
  toolsForModules,
  buildSystemPrompt
};
