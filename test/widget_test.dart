// ignore: deprecated_member_use
import 'package:flutter/material.dart' show MaterialApp, Scrollable;
import 'package:flutter_test/flutter_test.dart';
import 'package:keysathi_ai/main.dart';

void main() {
  testWidgets('home introduces KeySathi and its AI writing actions', (
    tester,
  ) async {
    await tester.pumpWidget(const KeySathiApp());

    expect(find.text('KeySathi'), findsOneWidget);
    expect(find.text('Your words.\nA little more you.'), findsOneWidget);
    expect(find.text('Reply'), findsOneWidget);
    expect(find.text('Rewrite'), findsOneWidget);
    expect(find.text('Fix'), findsOneWidget);
    expect(find.text('Translate'), findsOneWidget);
    await tester.scrollUntilVisible(
      find.textContaining('Your typing stays yours'),
      350,
      scrollable: find.byType(Scrollable).first,
    );
    expect(find.textContaining('Your typing stays yours'), findsOneWidget);
  });

  testWidgets('AI action selector updates keyboard preview', (tester) async {
    await tester.pumpWidget(const KeySathiApp());
    await tester.ensureVisible(find.text('Rewrite'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Rewrite'));
    await tester.pumpAndSettle();

    expect(find.text('Rewrite with AI'), findsOneWidget);
  });

  testWidgets('Hub settings never prefill an app token', (tester) async {
    await tester.pumpWidget(const MaterialApp(home: HubSettingsScreen()));
    await tester.pumpAndSettle();

    expect(find.text('Connect AI Key Hub'), findsNothing);
    expect(find.text('Hub URL'), findsOneWidget);
    expect(find.text('Connected App ID'), findsOneWidget);
    expect(find.text('New app token'), findsOneWidget);
  });
}
