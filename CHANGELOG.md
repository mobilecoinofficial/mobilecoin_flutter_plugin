## 0.2.1

- Android now reports four consensus rejections under their own status: `FEE_ERROR`, `MISSING_MEMO`, `TOMBSTONE_BLOCK_TOO_FAR` and `INPUT_ALREADY_SPENT`, which covers a spent key image and an existing output public key. Every other rejection stays `INVALID_TRANSACTION`. In 0.2.0 the `switch` in `FfiMobileCoinClient.sendFunds` didn't have a `break`, so each of these reached the plugin as `INVALID_TRANSACTION`.
- An app that counts `INPUT_ALREADY_SPENT` as a success should take this version together with its change that resubmits the stored signed transaction. Without that change, a send whose input another send spent will show as sent.
- The Android dependency is now `com.mobilecoin:android-sdk` 6.1.7, up from 6.1.5. A fee estimate and `createPendingTransaction` read the coins that the last completed refresh stored, without a Fog request first. When another send from this device or another device spent one of those coins after that refresh, consensus rejects the transaction at `sendFunds` as `INPUT_ALREADY_SPENT`, so the bullet above applies to this case too. A new transaction's tombstone block now follows the consensus block index, which costs one consensus request in each `createPendingTransaction`. The version also contains the `protobuf-javalite` 3.25.8 bump from 6.1.6, which fixes CVE-2024-7254.

## 0.2.0

- **Breaking.** MistySwap is removed. `MobileCoinConfig.mistyswapUrl`, `ServiceConfig.mistyswapMrEnclave`, the nine `MobileCoinFlutterClient.attestedMistySwapClient*` methods and the generated `mistyswap_common`/`mistyswap_offramp`/`mistyswap_onramp` protos are gone, along with the `mistyswap` Java package, `FfiMistySwap.swift` and their platform-channel handlers. A consumer still naming any of them does not compile; one that already passes `mistyswapUrl: null` drops the argument.
- `MobileCoinConfig.useTestNet` is removed. Its only reader was the Android guard that skipped building a Mistyswap client on testnet (`ce45d72`); iOS never read it. With Mistyswap gone the flag reaches `FfiMobileCoinClient.create` and is dropped, so a consumer setting it is describing a behaviour the plugin no longer has. It goes now rather than in a second breaking release. `FfiMobileCoinClient.create` also stops declaring `AttestationException`, which only the Mistyswap client construction could throw.
- Mistysign is unaffected. It shares no code with the removed surface — `MistysignAttestedSession` referenced `AttestedMistySwapClient` only in javadoc, now reworded — and its enclave measurement continues to arrive through `MistysignMrEnclave`, not `ServiceConfig`. That a Mistysign enclave verifies against a mistyswap-built measurement is a fact about the enclave, not a dependency on this code.
- `createMobileCoinClient` no longer takes a mistyswap URL on either platform. iOS built the client through a two-branch `MobileCoinClient.Config.make` that chose an overload on whether the URL was present; only the branch without it remains, so the SDK's mistyswap-aware overload is no longer called from here.
- The plugin no longer generates or ships protos. Mistyswap was their only consumer: `lib/src/protobufs/` is removed whole, including the `attest` and `google.protobuf.Empty` messages that came along for the ride, because nothing in `lib/`, `test/`, `example/` or any consumer imported them and `mobilecoin_flutter.dart` never exported them. `buf.gen.yaml` and `bin/protobuf_update.sh` go with them -- the script's single `buf generate` call named the `misty-swap` module, so keeping it would regenerate the twelve files this release deletes. The `protobuf`, `grpc` and `fixnum` dependencies existed only for the generated code and are dropped. A consumer needing `attest` protos declares them itself, as the Sentz app already does.
- `ServiceConfig` now counts `hardeningAdvisories` in its equality. The field had been missing from `props` since the class was written, so two configs differing only in their advisories compared equal — a remote config that widened the accepted advisories looked like no change at all. Found while removing `mistyswapMrEnclave` from the same list.
- The SwiftPM floor for `MobileCoin-Swift` is 7.1.0, up from 6.1.0. 7.0.0 is the release that removes Mistyswap, so it is the first version the iOS sources here can resolve now that they no longer name it; 7.1.0 is the one that lets a `DefaultHttpRequester` name its own timeouts, which the resource-timeout field below needs. The floor moves rather than just the lock, because a 6.x floor will not resolve a 7.x major on its own. That release also carries breaking trust-root changes of its own: `HttpRequester` requires a fog and a consensus setter answering with a `Result`, and `SecTrust` now fails a chain the system refuses. An app supplying its own `HttpRequester` has to meet the new protocol.
- The example app's two `Package.resolved` copies drop to three pins from twenty-two. MobileCoin-Swift 7.1.0 and libmobilecoin 7.0.0 carry no gRPC target, so grpc-swift and the whole SwiftNIO graph leave with it. Both copies are regenerated together; a resolve updates only the container it ran in, and CI compares them.
- Add `MobileCoinConfig.iosHttpResourceTimeoutSeconds`, an optional cap on how long one whole HTTP transfer may take. `FfiMobileCoinClient.Create` now builds its `DefaultHttpRequester` with a 300 second resource timeout instead of taking the SDK's 40, which equalled the idle timeout and so left a transfer no room to be slow without also being idle — on an account with a large RNG set, a single fog response still arriving at 40 seconds fails the round trip, and one failed round trip fails the whole scan, so the wallet keeps serving the balance from whenever a scan last succeeded. The budget is not fog-only: `MobileCoinClient` builds one requester and hands it to the consensus and blockchain connections too, so a transaction submit runs under it as well. Null omits the key and leaves the native 300 standing; Android ignores it, because its SDK exposes no equivalent setting. Existing callers need no edit.

## 0.1.1

- Add `MobileCoinFlutterClient.getTxOutPublicKeys`, which derives the payload and change TxOut public keys a transaction built from a given `RngSeed` would carry, without selecting inputs, building a transaction, or holding the balance to build one. Pass the same seed to `createPendingTransaction` later and it carries those exact keys.
- The Android dependency is now `com.mobilecoin:android-sdk` 6.1.5, up from 6.1.3, for `MobileCoinClient.getTxOutContexts`. A consumer resolving below it gets a plugin whose new method cannot compile. iOS needs no change: `txOutContexts` has shipped since `MobileCoin-Swift` 6.0.7, under the 6.1.0 SwiftPM floor already in place.
- Every method taking an `rngSeed` now rejects a seed holding a code unit above `0xFF` instead of quietly truncating it to a different byte, and no longer repeats the seed in the exception message. This tightens `createPendingTransaction` as well as the new method: a seed of 32 characters that are not all single-byte used to reach native as bytes the caller never meant.

## 0.1.0

- Swift Package Manager is the only iOS distribution route. `ios/mobilecoin_flutter.podspec` is deleted, so a consuming app sets `enable-swift-package-manager: true` under `flutter: config:` and resolves `mobilecoin_flutter` as a Swift package. Flutter 3.35.0 is the first stable release that reads that pubspec key, and an app on an older SDK runs `flutter config --enable-swift-package-manager` instead.
- An app that reaches this plugin through CocoaPods switches route and commits a regenerated `ios/Podfile.lock`. The regenerated lock drops the `mobilecoin_flutter` pod along with the `MobileCoin/CoreHTTP` and `LibMobileCoin/CoreHTTP` pods only it pulled in, and the app takes `MobileCoin-Swift` 6.1.0 or newer and the rest of that SwiftPM graph into its own `Package.resolved`.
- The SwiftPM floor for `MobileCoin-Swift` is 6.1.0. Every 6.0.x tag vendors `libmobilecoin` as a git submodule whose gitlink the reseeded libmobilecoin repository refuses, so SwiftPM fails those checkouts.

## 0.0.6

- iOS now emits `blockCount` in the account activity JSON as a number rather than a quoted string, matching what Android has always sent. A consumer that parsed the iOS value as a `String` needs to read it as an `int`.

## 0.0.5

- The iOS deployment target is now 15.0, up from 12.2. Flutter 3.41 requires 13.0 of its own, and the Sentz app already builds at 15.0.
- `MistysignAttestedSession` now works on Android as well as iOS. `create()` throws `UnsupportedError` only on platforms other than those two.
- Native failures that declare a `ChannelErrorCode` now reach Dart under that code rather than the catch-all `NATIVE`, so Android surfaces the same `MistysignAttestedSessionErrorCode` values as iOS.
- `MistysignAttestedSession.authBeginRequestData` now throws `ArgumentError` on an empty `responderId`, and the iOS plugin rejects one as well. The iOS SDK treats the native handshake as infallible and traps the process on one, where Android reports an invalid uri.
- Add `MistysignAttestedSessionErrorCode.invalidTrustedIdentity`, raised when a trusted identity cannot be read. Previously this shared `attestationFailed` with an enclave whose evidence did not match, so a local configuration fault and a real attestation failure were indistinguishable. Callers matching on `attestationFailed` to detect a bad identity need to match the new code instead.

## 0.0.4

- Add `ios/mobilecoin_flutter/Package.swift`. The iOS side now builds through Swift Package Manager or CocoaPods, both from the same source tree.
- The iOS plugin now registers directly from `SwiftMobileCoinPlugin`; the `MobileCoinFlutterPlugin` Objective-C trampoline is gone and the sources moved to `ios/mobilecoin_flutter/Sources/mobilecoin_flutter/`. Consuming apps need a clean pod install.
- Raise the iOS dependency to `MobileCoin/CoreHTTP ~> 6.0.6`, which floats SwiftProtobuf to 1.38 and up. Those versions emit `nonisolated extension`, so a consumer on a pre-Swift-6.1 toolchain has to pin `SwiftProtobuf` to 1.29.0 in its own Podfile.

## 0.0.3

- Add `MistysignAttestedSession`, an iOS-only bridge to the Mistysign attested channel. Throws `UnsupportedError` on Android.

## 0.0.2

## Breaking Changes

- `receiptId` is no longer being returned from `sendFunds`. It has been moved to the response from `createPendingTransaction`

## 0.0.1

* Initial open source release.
