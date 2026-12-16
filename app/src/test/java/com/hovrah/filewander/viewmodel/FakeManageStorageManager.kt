package com.hovrah.filewander.viewmodel

import com.hovrah.filewander.data.filesystem.ManageStorageManager
import com.hovrah.filewander.data.filesystem.ManageStorageResult

// фейк для ManageStorageManager
class FakeManageStorageManager(
    var result: ManageStorageResult = ManageStorageResult.GRANTED
) : ManageStorageManager {

    var checkCallsCount = 0
        private set // внутри класс менять, вне - читать

    override fun checkExternalStorage(): ManageStorageResult {
        checkCallsCount++
        return result
    }
}
