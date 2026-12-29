/* SPDX-License-Identifier: GPL-3.0-or-later
 * Host test. Args: uncompressed .tzf, .onnx, language, 16kHz mono PCM s16le (or "-" for silence).
 */
#include <stdio.h>
#include <stdlib.h>
#include <stdint.h>
#include <string.h>
#include "tinyasr.h"
int main(int argc,char **argv){
    if(argc!=5)return 2;
    char err[512]={0};
    tinyasr_models *m=tinyasr_load_file(argv[1],argv[2],err,sizeof err);
    if(!m){fprintf(stderr,"load: %s\n",err);return 3;}
    tinyasr_set_threads(m,2);
    printf("API %u; model languages:",tinyasr_version());
    for(uint32_t i=0;i<tinyasr_lang_count(m);i++)printf(" %s",tinyasr_lang(m,i));
    puts("");
    tinyasr_session *s=tinyasr_session_new(m,argv[3],NULL,4,0,err,sizeof err);
    if(!s){fprintf(stderr,"session: %s\n",err);tinyasr_free(m);return 4;}
    float f[3200]={0}; int16_t pcm[3200];
    if(strcmp(argv[4],"-")==0){for(int i=0;i<15;i++)puts(tinyasr_session_push(s,f,3200));}
    else{
        FILE *in=fopen(argv[4],"rb");
        if(!in)return 5;
        size_t n;
        while((n=fread(pcm,2,3200,in))>0){
            for(size_t i=0;i<n;i++)f[i]=pcm[i]/32768.0f;
            const char *ev=tinyasr_session_push(s,f,n);if(ev&&strcmp(ev,"[]"))puts(ev);
        }
        fclose(in);
    }
    puts(tinyasr_session_finish(s));
    tinyasr_session_free(s);tinyasr_free(m);
    return 0;
}
