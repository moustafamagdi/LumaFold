"""Run with the downloaded TinyCLIP ONNX and tokenizer folder as argv[1]."""
import sys, pathlib, numpy as np, onnxruntime as rt, onnx
from tokenizers import Tokenizer
src=pathlib.Path(sys.argv[1])
dest=pathlib.Path("app/src/main/assets")
groups=[
 ["a peaceful movie scene","a landscape or an empty room","ordinary people talking","a colorful pattern or text","a normal everyday photograph","a smiling face","people running or playing soccer","red clothing or red paint","people hugging or smiling together","a group of people standing in a crowd","a dance performance on stage"],
 ["a couple kissing on the lips","a romantic kiss in a movie"],
 ["a person being killed in a murder scene","a fatal attack in a violent movie"],
 ["people fighting and punching each other","a physical assault in a movie","two boxers exchanging punches in a boxing ring","a boxer throwing a punch with boxing gloves","two wrestlers grappling and throwing each other to the ground","a man choking another man in a headlock","a martial arts fight with kicks and punches","boxing training with raised fists and punch mitts","a close up of a chokehold during a fight","a rear naked choke in mixed martial arts","boxers practicing punches in a gym","people sparring in a kickboxing class","a man with his arm around another man's neck in a choke hold"],
 ["blood splattered on a person","a pool of blood in a movie","blood stains on the ground","a puddle of red blood on the pavement"],
 ["a close up of an open wound","an injured person with a bleeding cut"],
 ["a partially nude adult","an adult wearing revealing lingerie","an adult in a bikini at the beach"]
]
model=str(src/'model_quantized.onnx')
if '--prompts-only' not in sys.argv: onnx.utils.extract_model(model,str(dest/'vision.onnx'),['pixel_values'],['image_embeds'])
tok=Tokenizer.from_file(str(src/'tokenizer.json'))
tok.enable_padding(pad_id=0)
items=tok.encode_batch(sum(groups,[]))
session=rt.InferenceSession(model)
vec=session.run(['text_embeds'],dict(pixel_values=np.zeros((1,3,224,224),np.float32),input_ids=np.array([i.ids for i in items],np.int64),attention_mask=np.array([i.attention_mask for i in items],np.int64)))[0]
assert vec.shape==(len(items),512) and np.isfinite(vec).all()
print(np.linalg.norm(vec,axis=1))
vec.astype('<f4').tofile(dest/'prompts.bin')
