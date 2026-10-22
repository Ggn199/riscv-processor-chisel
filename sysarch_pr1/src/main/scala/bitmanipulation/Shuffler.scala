package bitmanipulation

import chisel3._
import chisel3.util._

abstract class AbstractShuffler(bitWidth: Int) extends Module {
  val io = IO(new Bundle {
    val input = Input(UInt(bitWidth.W))
    val pattern = Input(UInt((log2Ceil(bitWidth) - 1).W))
    val unshuffle = Input(UInt(1.W))
    val result = Output(UInt(bitWidth.W))
  })
}

class Shuffler(bitWidth: Int) extends AbstractShuffler(bitWidth) {

  val shuffleStage = Array.fill(log2Ceil(bitWidth))(Wire(Vec(bitWidth, Bool())))
  val unshuffleStage = Array.fill(log2Ceil(bitWidth))(Wire(Vec(bitWidth, Bool())))
  for(i <- 0 until bitWidth){
    shuffleStage(0)(i) := io.input(i)
    unshuffleStage(0)(i) := io.input(i)
  }

for(i <- 0 until (log2Ceil(bitWidth) - 1)){
  val ind = (log2Ceil(bitWidth) - 2) - i
  val shufLen = 1 << ind
  var pos = 0
  for(j <- 0 until bitWidth by shufLen){
    when(io.pattern(ind) === 0.U) {
      for(k <- 0 until shufLen)
        shuffleStage(i+1)(j+k) := shuffleStage(i)(j+k)
      }
    .otherwise {
      for(k <- 0 until shufLen){
        if(pos % 4 == 0 || pos % 4 == 3){
          shuffleStage(i+1)(j+k) := shuffleStage(i)(j+k)
        } else if(pos % 4 == 1){
          shuffleStage(i+1)(j+k) := shuffleStage(i)(j+k+shufLen)
        } else{
          shuffleStage(i+1)(j+k) := shuffleStage(i)(j+k-shufLen)
        }
      }
    }
    pos += 1
  }
}

  //UNSHIFFLING
for(i <- 0 until (log2Ceil(bitWidth) - 1)){
  val ind = i
  val unshufLen = 1 << ind
  var pos = 0
  for(j <- 0 until bitWidth by unshufLen){
    when(io.pattern(ind) === 0.U) {
      for(k <- 0 until unshufLen)
        unshuffleStage(i+1)(j+k) := unshuffleStage(i)(j+k)
      }
    .otherwise {
      for(k <- 0 until unshufLen){
        if(pos % 4 == 0 || pos % 4 == 3){
          unshuffleStage(i+1)(j+k) := unshuffleStage(i)(j+k)
        } else if(pos % 4 == 1){
          unshuffleStage(i+1)(j+k) := unshuffleStage(i)(j+k+unshufLen)
        } else{
          unshuffleStage(i+1)(j+k) := unshuffleStage(i)(j+k-unshufLen)
        }
      }
    }
    pos += 1
  }
}

  io.result := Mux(io.unshuffle.asBool,unshuffleStage(log2Ceil(bitWidth) - 1).asUInt,
    shuffleStage(log2Ceil(bitWidth) - 1).asUInt)

}
