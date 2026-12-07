import 'package:flutter_markdown_plus/flutter_markdown_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../auth/logout_button.dart';
import '../network/error_response.dart';
import 'chat_api.dart';
import 'chat_message.dart';
import 'chat_provider.dart';

class ChatScreen extends ConsumerStatefulWidget {
  const ChatScreen({super.key});

  @override
  ConsumerState<ChatScreen> createState() => _ChatScreenState();
}

class _ChatScreenState extends ConsumerState<ChatScreen> {
  final _inputController = TextEditingController();
  final _scrollController = ScrollController();

  @override
  void dispose() {
    _inputController.dispose();
    _scrollController.dispose();
    super.dispose();
  }

  void _scrollToBottom() {  //메시지가 바뀔때 호출됨
    WidgetsBinding.instance.addPostFrameCallback((_) { //watch나 setstate로 인해 새로 그려질때 화면이 그려진 후에 진행하라는 콜백(1회용이라 한번 실행 후 지워짐)
      if (_scrollController.hasClients) { //controller: _scrollController 설정한 리스트뷰가 있는지 확인
        _scrollController.jumpTo(_scrollController.position.maxScrollExtent); //스크롤 할수 있는 가장아래로 이동
      }
    });
  }

  Future<void> _send() async {
    final text = _inputController.text;
    _inputController.clear();
    await ref.read(chatProvider.notifier).send(text);
  }

  Future<void> _openConversationList() async {
    final conversationId = await context.push<String>('/chat/conversations'); //해당 화면으로 이동 후 돌아 올때까지 기다림(돌아올때 대화창 id를 돌려줌)
    if (conversationId == null) return;

    try {
      await ref.read(chatProvider.notifier).open(conversationId);
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(SnackBar(content: Text(e.toErrorMessage())));
      }
    }
  }

  Future<void> _confirm(ChatMessage message, PendingActionResponse action) async {
    try {
      await ref.read(chatProvider.notifier).confirm(message, action);
      if (mounted) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(const SnackBar(content: Text('삭제했습니다.')));
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(SnackBar(content: Text(e.toErrorMessage())));
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(chatProvider);

    ref.listen(chatProvider, (previous, next) {
      _scrollToBottom();
    });

    return Scaffold(
      appBar: AppBar(
        title: const Text('챗봇'),
        actions: [
          TextButton(
            onPressed: () => ref.read(chatProvider.notifier).newConversation(),
            child: const Text('새 대화'),
          ),
          TextButton(
            onPressed: _openConversationList,
            child: const Text('대화 목록'),
          ),
          const LogoutButton(),
        ],
      ),
      body: Column(
        children: [
          Expanded(
            child: ListView.builder(
              controller: _scrollController,
              padding: const EdgeInsets.all(12),
              itemCount: state.messages.length,
              itemBuilder: (context, index) {
                return _buildBubble(state.messages[index]);
              },
            ),
          ),
          _buildInput(state.sending),
        ],
      ),
    );
  }

  Widget _buildBubble(ChatMessage message) {
    return Align(
      alignment: message.isMine ? Alignment.centerRight : Alignment.centerLeft,
      child: Container(
        margin: const EdgeInsets.symmetric(vertical: 4),
        padding: const EdgeInsets.all(12),
        constraints: BoxConstraints(
          maxWidth: MediaQuery.of(context).size.width * 0.75,
        ),
        decoration: BoxDecoration(
          color: message.isMine
              ? const Color(0xFFD6E9FF)
              : const Color(0xFFF1F1F1),
          borderRadius: BorderRadius.circular(12),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (message.toolLabel != null)
              Text(
                message.toolLabel!,
                style: const TextStyle(color: Color(0xFF777777), fontSize: 12),
              ),
            if (message.isMine)
              Text(message.text)
            else
              MarkdownBody(data: message.text),
            for (final action in message.pendingActions)
              OutlinedButton(
                onPressed: () => _confirm(message, action),
                child: Text('확인: ${action.summary}'),
              ),
          ],
        ),
      ),
    );
  }

  Widget _buildInput(bool sending) {
    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(12, 4, 12, 8),
        child: Row(
          children: [
            Expanded(
              child: TextField(
                controller: _inputController,
                decoration: const InputDecoration(hintText: '메시지 입력'),
              ),
            ),
            const SizedBox(width: 8),
            FilledButton(
              onPressed: sending ? null : _send,
              child: const Text('전송'),
            ),
          ],
        ),
      ),
    );
  }
}
