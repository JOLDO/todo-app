import 'package:go_router/go_router.dart';

import 'auth/login_screen.dart';
import 'auth/signup_screen.dart';
import 'auth/splash_screen.dart';
import 'chat/chat_screen.dart';
import 'chat/conversation_list_screen.dart';
import 'main_shell.dart';
import 'notification/notification_screen.dart';
import 'todo/todo_detail_screen.dart';
import 'todo/todo_form_screen.dart';
import 'todo/todo_list_screen.dart';
import 'todo/todo_stats_screen.dart';
import 'user/my_page_screen.dart';

final router = GoRouter(
  initialLocation: '/splash', //첫화면
  routes: [
    GoRoute(path: '/splash', builder: (context, state) => const SplashScreen()),
    GoRoute(path: '/login', builder: (context, state) => const LoginScreen()),
    GoRoute(path: '/signup', builder: (context, state) => const SignupScreen()),
    StatefulShellRoute.indexedStack(  //탭 화면 4개를 다 살려두고 선택된 탭만 보여줌 (탭 옮겨도 이전 화면 유지)
      builder: (context, state, navigationShell) =>
          MainShell(navigationShell: navigationShell),  //navigationShell - index등의 정보 + 탭의 화면을 넣어줌
      branches: [
        StatefulShellBranch(  //main_shell.dart의 탭 버튼 순서에 맞게 경로 지정
          routes: [
            GoRoute(
              path: '/todos',
              builder: (context, state) => const TodoListScreen(),
              routes: [
                GoRoute(  //todos/new
                  path: 'new',  //:id로 하면 아무 글자나 다 잡기 때문에 new가 위에 있어야 new로 진입 가능
                  builder: (context, state) => const TodoFormScreen(),
                ),
                GoRoute(
                  path: ':id',  //:id는 서버의 {id}와 같고 /todos/3이런식으로됨
                  builder: (context, state) => TodoDetailScreen(
                    todoId: int.parse(state.pathParameters['id']!), //경로 변수
                  ),
                  routes: [
                    GoRoute(
                      path: 'edit',
                      builder: (context, state) => TodoFormScreen(
                        todoId: int.parse(state.pathParameters['id']!),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ],
        ),
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: '/chat',
              builder: (context, state) => const ChatScreen(),
              routes: [
                GoRoute(
                  path: 'conversations',
                  builder: (context, state) => const ConversationListScreen(),
                ),
              ],
            ),
          ],
        ),
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: '/notifications',
              builder: (context, state) => const NotificationScreen(),
              routes: [
                GoRoute(
                  path: 'todos/:id',
                  builder: (context, state) => TodoDetailScreen(
                    todoId: int.parse(state.pathParameters['id']!),
                  ),
                  routes: [
                    GoRoute(
                      path: 'edit',
                      builder: (context, state) => TodoFormScreen(
                        todoId: int.parse(state.pathParameters['id']!),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ],
        ),
        StatefulShellBranch(
          routes: [
            GoRoute(
              path: '/mypage',
              builder: (context, state) => const MyPageScreen(),
              routes: [
                GoRoute(
                  path: 'stats',
                  builder: (context, state) => const TodoStatsScreen(),
                ),
              ],
            ),
          ],
        ),
      ],
    ),
  ],
);
