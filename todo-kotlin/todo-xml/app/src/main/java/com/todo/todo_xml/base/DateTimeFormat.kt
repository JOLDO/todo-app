package com.todo.todo_xml.base

fun formatDateTime(dateTime: String): String = dateTime.substring(0, 16).replace('T', ' ')
