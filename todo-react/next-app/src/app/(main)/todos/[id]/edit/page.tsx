"use client";

import { use } from "react";
import TodoForm from "../../TodoForm";

export default function EditTodoPage({ params }: PageProps<"/todos/[id]/edit">) {
  const id = Number(use(params).id);
  return <TodoForm todoId={id} />;
}
