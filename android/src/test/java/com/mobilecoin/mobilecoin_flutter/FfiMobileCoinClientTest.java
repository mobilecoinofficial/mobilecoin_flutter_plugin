// Copyright (c) 2021-2026 MobileCoin. All rights reserved.

package com.mobilecoin.mobilecoin_flutter;

import static org.junit.Assert.assertEquals;

import consensus_common.ConsensusCommon.ProposeTxResult;
import org.junit.Test;

public class FfiMobileCoinClientTest {

    @Test
    public void submitStatusFor_mapsAnAlreadySpentKeyImageToInputAlreadySpent() {
        assertEquals("INPUT_ALREADY_SPENT",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.ContainsSpentKeyImage));
    }

    @Test
    public void submitStatusFor_mapsAnExistingOutputPublicKeyToInputAlreadySpent() {
        assertEquals("INPUT_ALREADY_SPENT", FfiMobileCoinClient.submitStatusFor(
                ProposeTxResult.ContainsExistingOutputPublicKey));
    }

    @Test
    public void submitStatusFor_mapsAFeeErrorToFeeError() {
        assertEquals("FEE_ERROR",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.TxFeeError));
    }

    @Test
    public void submitStatusFor_mapsAMissingMemoToMissingMemo() {
        assertEquals("MISSING_MEMO",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.MissingMemo));
    }

    @Test
    public void submitStatusFor_mapsATooFarTombstoneToTombstoneBlockTooFar() {
        assertEquals("TOMBSTONE_BLOCK_TOO_FAR",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.TombstoneBlockTooFar));
    }

    @Test
    public void submitStatusFor_mapsEveryOtherRejectionToInvalidTransaction() {
        assertEquals("INVALID_TRANSACTION",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.InvalidRangeProof));
        assertEquals("INVALID_TRANSACTION",
                FfiMobileCoinClient.submitStatusFor(ProposeTxResult.UNRECOGNIZED));
    }
}
